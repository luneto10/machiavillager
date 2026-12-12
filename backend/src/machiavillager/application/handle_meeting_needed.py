"""Answers one meeting_needed event: writes the whole talk in one call, sent as deliver_meeting."""

import logging
import re
import time
from collections import deque
from collections.abc import Callable
from typing import Final

from machiavillager.application.meeting_prompt import build_meeting_prompt
from machiavillager.application.ports import (
    BridgeUnavailable,
    GameBridge,
    MeetingRequest,
    MeetingWriter,
)
from machiavillager.application.prompt_builder import ProfanityLevel
from machiavillager.domain.protocol import (
    MAX_TIMEOUT_MS,
    PROTOCOL_VERSION,
    DeliverMeetingAction,
    DeliverMeetingArgs,
    MeetingNeededData,
    MeetingNeededEvent,
    Succeeded,
)
from machiavillager.domain.protocol.common import MAX_MEETING_LINE_LENGTH
from machiavillager.domain.text_clean import speakable

logger = logging.getLogger(__name__)

HOUR_SECONDS: Final = 3600.0
# The script is plain spoken text: no placeholder braces reach the mod's speech.
BRACES: Final = ("{", "}")


def _mentions_number(line: str, number: int) -> bool:
    """Whether the exact decimal number appears in the line, not as part of a longer one."""

    # A digit or a minus sign next to it would make a different number, so that match is refused.
    return re.search(rf"(?<![\d-]){re.escape(str(number))}(?!\d)", line) is not None


def checked_lines(data: MeetingNeededData, raw: list[str]) -> list[str] | None:
    """The talk's lines when all pass the rules, or None when the whole script is refused."""

    # The count comes first: a short or long script is refused without reading its text.
    if len(raw) != len(data.topics):
        logger.info(
            "meeting %s refused: %d lines for %d topics",
            data.meeting_id,
            len(raw),
            len(data.topics),
        )
        return None

    # Emoji and dashes are fixed first, as for every line that is read aloud.
    cleaned = speakable(raw)
    if len(cleaned) != len(raw):
        logger.info(
            "meeting %s refused: %d lines empty after cleaning",
            data.meeting_id,
            len(raw) - len(cleaned),
        )
        return None

    # Each line must still be speakable in length, after the cleaning.
    if any(not 1 <= len(line) <= MAX_MEETING_LINE_LENGTH for line in cleaned):
        logger.info(
            "meeting %s refused: a line is outside 1..%d characters",
            data.meeting_id,
            MAX_MEETING_LINE_LENGTH,
        )
        return None

    # Braces would be spoken as they are, so the whole script is refused.
    if any(brace in line for line in cleaned for brace in BRACES):
        logger.info("meeting %s refused: a line holds a brace", data.meeting_id)
        return None

    # The village line must carry the real numbers, or the talk points at nothing.
    if data.village is not None:
        village_line = cleaned[data.topics.index("village")]
        if not (
            _mentions_number(village_line, data.village.x)
            and _mentions_number(village_line, data.village.z)
        ):
            logger.info("meeting %s refused: the village line lacks its numbers", data.meeting_id)
            return None
    return cleaned


class HandleMeetingNeeded:
    """Writes each summoned meeting's talk: one script in flight per id, and an hourly cap."""

    def __init__(
        self,
        writer: MeetingWriter,
        bridge: GameBridge,
        new_request_id: Callable[[], str],
        read_persona: Callable[[], str],
        clock: Callable[[], float] = time.monotonic,
        *,
        language: str,
        profanity: ProfanityLevel,
        meetings_per_hour: int,
    ) -> None:
        self._writer = writer
        self._bridge = bridge
        self._new_request_id = new_request_id
        self._read_persona = read_persona
        self._clock = clock
        self._language = language
        self._profanity = profanity
        self._meetings_per_hour = meetings_per_hour
        self._in_flight: set[str] = set()
        # Start times of the scripts in the last hour, oldest first.
        self._attempts: deque[float] = deque()

    async def __call__(self, event: MeetingNeededEvent) -> None:
        meeting_id = event.data.meeting_id
        now = self._clock()

        # Attempts older than an hour stop counting toward the cap before it is checked.
        self._forget_old_attempts(now)
        reason = self._skip_reason(meeting_id)
        if reason is not None:
            logger.info("meeting_needed skipped: %s", reason)
            return

        # Recorded before the writer runs, so a second event for this meeting is skipped meanwhile.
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
        """Why this event gets no script, or None when it may be written."""

        # Two scripts for one meeting at once would send it twice.
        if meeting_id in self._in_flight:
            return "in_flight"

        # The cap counts every attempt in the last hour, failed ones too, so the budget holds.
        if len(self._attempts) >= self._meetings_per_hour:
            return "hourly_cap"
        return None

    async def _deliver(self, data: MeetingNeededData) -> None:
        """Write the whole talk in one call and send it, only when it passes the checks."""

        messages = build_meeting_prompt(
            self._read_persona(),
            data,
            language=self._language,
            profanity=self._profanity,
        )

        # The writer does not raise for provider problems; this guards against anything else.
        try:
            raw = await self._writer.write_meeting(MeetingRequest(messages=messages))
        except Exception as error:
            # Type name only: the error text can hold provider details.
            logger.warning("meeting %s writer failed: %s", data.meeting_id, type(error).__name__)
            return

        lines = checked_lines(data, raw)
        if lines is None:
            return

        # Timeout matches deliver_lines: the mod may take as long as it needs to store the talk.
        action = DeliverMeetingAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=self._new_request_id(),
            action="deliver_meeting",
            args=DeliverMeetingArgs(meeting_id=data.meeting_id, lines=lines),
            timeout_ms=MAX_TIMEOUT_MS,
        )
        try:
            status = await self._bridge.request(action)
        except BridgeUnavailable:
            logger.info("meeting %s not sent: no mod is connected", action.request_id)
            return

        # Only a stored talk counts as sent; the mod falls back to its pools on any other end.
        if not isinstance(status, Succeeded):
            logger.info("deliver_meeting not stored: %s", status.status)
            return

        # Only the request id and the status are logged, never the lines.
        logger.info("meeting %s finished: %s", action.request_id, status.status)
