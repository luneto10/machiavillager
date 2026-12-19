"""Answers one meeting_reply event: classifies the player's answer and sends his closing line."""

import logging
import time
from collections.abc import Callable
from typing import Final, get_args

from machiavillager.application.attempt_guard import HourlyCap, InFlightGuard
from machiavillager.application.conversation_store import NPC_SPEAKER, ConversationStore, player_key
from machiavillager.application.delivery import send_logged
from machiavillager.application.handle_meeting_needed import BRACES
from machiavillager.application.meeting_reply_prompt import build_meeting_reply_prompt
from machiavillager.application.ports import (
    GameBridge,
    MeetingReplyRequest,
    MeetingReplyResult,
    MeetingReplyWriter,
)
from machiavillager.application.prompt_builder import ConversationLine, ProfanityLevel
from machiavillager.domain.protocol import (
    MAX_TIMEOUT_MS,
    PROTOCOL_VERSION,
    DeliverMeetingReplyAction,
    DeliverMeetingReplyArgs,
    MeetingReplyData,
    MeetingReplyEvent,
)
from machiavillager.domain.protocol.common import MAX_MEETING_LINE_LENGTH, ReplyAnswer
from machiavillager.domain.text_clean import speakable

logger = logging.getLogger(__name__)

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
        language: Callable[[], str],
        profanity: Callable[[], ProfanityLevel],
        replies_per_hour: int,
        store: ConversationStore | None = None,
    ) -> None:
        self._writer = writer
        self._bridge = bridge
        self._new_request_id = new_request_id
        self._read_persona = read_persona
        # The thread he shares with each player: the reply reads it and what was said joins it.
        self._store = store
        self._clock = clock
        self._language = language
        self._profanity = profanity
        self._cap = HourlyCap(replies_per_hour, clock)
        self._in_flight = InFlightGuard[str]()

    async def __call__(self, event: MeetingReplyEvent) -> None:
        meeting_id = event.data.meeting_id

        # Two replies for one meeting at once would send it twice.
        if meeting_id in self._in_flight:
            logger.info("meeting_reply skipped: in_flight")
            return

        # The cap counts every attempt in the last hour, failed ones too, so the budget holds.
        if not self._cap.try_acquire():
            logger.info("meeting_reply skipped: hourly_cap")
            return

        # Held while the writer runs, so a second reply for this meeting is skipped meanwhile.
        with self._in_flight.hold(meeting_id):
            await self._deliver(event.data)

    def _history(self, data: MeetingReplyData) -> list[ConversationLine]:
        """The thread he shares with this player; empty when it cannot be named."""

        if self._store is None or data.player_uuid is None:
            return []
        return self._store.recent(player_key(data.player_uuid), self._clock())

    def _keep(self, data: MeetingReplyData, line: str) -> None:
        """Adds what the player said and his answer to the thread, so he remembers the talk."""

        if self._store is None or data.player_uuid is None:
            return
        key = player_key(data.player_uuid)
        now = self._clock()
        self._store.add(key, ConversationLine(data.player_name, data.text, from_npc=False), now)
        self._store.add(key, ConversationLine(NPC_SPEAKER, line, from_npc=True), now)

    async def _deliver(self, data: MeetingReplyData) -> None:
        """Classify the answer and send his line, only when it passes the checks."""

        messages = build_meeting_reply_prompt(
            self._read_persona(),
            data,
            language=self._language(),
            profanity=self._profanity(),
            history=self._history(data),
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

        self._keep(data, line)

        action = DeliverMeetingReplyAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=self._new_request_id(),
            action="deliver_meeting_reply",
            args=DeliverMeetingReplyArgs(meeting_id=data.meeting_id, answer=answer, line=line),
            timeout_ms=MAX_TIMEOUT_MS,
        )
        status = await send_logged(self._bridge, action, "meeting reply")
        if status is None:
            return

        # Only the ids, the answer and the status are logged, never the line or the player's text.
        logger.info("meeting %s reply %s finished: %s", data.meeting_id, answer, status.status)
