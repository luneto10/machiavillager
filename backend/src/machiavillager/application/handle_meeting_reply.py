"""Answers one meeting_reply event: classifies the player's answer and sends his closing line."""

import logging
import time
from collections import deque
from collections.abc import Callable
from typing import Final, get_args

from machiavillager.application.handle_meeting_needed import BRACES
from machiavillager.application.meeting_reply_prompt import build_meeting_reply_prompt
from machiavillager.application.ports import (
    BridgeUnavailable,
    GameBridge,
    MeetingReplyRequest,
    MeetingReplyResult,
    MeetingReplyWriter,
)
from machiavillager.application.prompt_builder import ProfanityLevel
from machiavillager.domain.protocol import (
    MAX_TIMEOUT_MS,
    PROTOCOL_VERSION,
    DeliverMeetingReplyAction,
    DeliverMeetingReplyArgs,
    MeetingReplyData,
    MeetingReplyEvent,
    Succeeded,
)
from machiavillager.domain.protocol.common import MAX_MEETING_LINE_LENGTH, ReplyAnswer
from machiavillager.domain.text_clean import speakable

logger = logging.getLogger(__name__)

HOUR_SECONDS: Final = 3600.0
REPLY_ANSWERS: Final = get_args(ReplyAnswer)


def checked_reply(result: MeetingReplyResult | None) -> tuple[ReplyAnswer, str] | None:
    """The answer and the line when both pass the rules, or None when the reply is refused."""

    # Nothing written, or the writer gave up: the mod falls back to its own closing line.
    if result is None:
        return None

    # An answer outside the three values is refused, so no other word reaches the contract.
    if result.answer not in REPLY_ANSWERS:
        logger.info("meeting reply refused: unknown answer")
        return None

    # Emoji and dashes are fixed first, as for every line that is read aloud.
    cleaned = speakable([result.line])
    if not cleaned:
        logger.info("meeting reply refused: line empty after cleaning")
        return None
    line = cleaned[0]

    # The line must still be speakable in length, and braces would be spoken as they are.
    if not 1 <= len(line) <= MAX_MEETING_LINE_LENGTH:
        logger.info("meeting reply refused: line outside 1..%d", MAX_MEETING_LINE_LENGTH)
        return None
    if any(brace in line for brace in BRACES):
        logger.info("meeting reply refused: line holds a brace")
        return None
    return result.answer, line


class HandleMeetingReply:
    """Answers each reply to a meeting: one in flight per meeting, and an hourly cap."""

    def __init__(
        self,
        writer: MeetingReplyWriter,
        bridge: GameBridge,
        new_request_id: Callable[[], str],
        read_persona: Callable[[], str],
        clock: Callable[[], float] = time.monotonic,
        *,
        language: str,
        profanity: ProfanityLevel,
        replies_per_hour: int,
    ) -> None:
        self._writer = writer
        self._bridge = bridge
        self._new_request_id = new_request_id
        self._read_persona = read_persona
        self._clock = clock
        self._language = language
        self._profanity = profanity
        self._replies_per_hour = replies_per_hour
        self._in_flight: set[str] = set()
        # Start times of the replies in the last hour, oldest first.
        self._attempts: deque[float] = deque()

    async def __call__(self, event: MeetingReplyEvent) -> None:
        meeting_id = event.data.meeting_id
        now = self._clock()

        # Attempts older than an hour stop counting toward the cap before it is checked.
        self._forget_old_attempts(now)
        reason = self._skip_reason(meeting_id)
        if reason is not None:
            logger.info("meeting_reply skipped: %s", reason)
            return

        # Recorded before the writer runs, so a second reply for this meeting is skipped meanwhile.
        self._attempts.append(now)
        self._in_flight.add(meeting_id)
        try:
            await self._deliver(event.data)
        finally:
            self._in_flight.discard(meeting_id)

    def _forget_old_attempts(self, now: float) -> None:
        """Drop the attempts that are over an hour old."""

        # The deque is in time order, so the old ones are always at the front.
        while self._attempts and now - self._attempts[0] >= HOUR_SECONDS:
            self._attempts.popleft()

    def _skip_reason(self, meeting_id: str) -> str | None:
        """Why this reply gets no answer, or None when it may be written."""

        # Two replies for one meeting at once would send it twice.
        if meeting_id in self._in_flight:
            return "in_flight"

        # The cap counts every attempt in the last hour, failed ones too, so the budget holds.
        if len(self._attempts) >= self._replies_per_hour:
            return "hourly_cap"
        return None

    async def _deliver(self, data: MeetingReplyData) -> None:
        """Classify the answer and send his line, only when it passes the checks."""

        messages = build_meeting_reply_prompt(
            self._read_persona(),
            data,
            language=self._language,
            profanity=self._profanity,
        )

        # The writer does not raise for provider problems; this guards against anything else.
        try:
            result = await self._writer.write_reply(MeetingReplyRequest(messages=messages))
        except Exception as error:
            # Type name only: the error text can hold provider details.
            logger.warning(
                "meeting %s reply writer failed: %s", data.meeting_id, type(error).__name__
            )
            return

        checked = checked_reply(result)
        if checked is None:
            return
        answer, line = checked

        action = DeliverMeetingReplyAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=self._new_request_id(),
            action="deliver_meeting_reply",
            args=DeliverMeetingReplyArgs(meeting_id=data.meeting_id, answer=answer, line=line),
            timeout_ms=MAX_TIMEOUT_MS,
        )
        try:
            status = await self._bridge.request(action)
        except BridgeUnavailable:
            logger.info("meeting reply %s not sent: no mod is connected", action.request_id)
            return

        # Only a stored line counts as sent; the mod falls back to its closing pool otherwise.
        if not isinstance(status, Succeeded):
            logger.info("deliver_meeting_reply not stored: %s", status.status)
            return

        # Only the ids, the answer and the status are logged, never the line or the player's text.
        logger.info("meeting %s reply %s finished: %s", data.meeting_id, answer, status.status)
