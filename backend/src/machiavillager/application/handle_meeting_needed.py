"""Answers one meeting_needed event: writes the whole talk in one call, sent as deliver_meeting."""

import logging
import re
import time
from collections.abc import Callable
from typing import Final

from machiavillager.application.attempt_guard import HourlyCap, InFlightGuard
from machiavillager.application.delivery import send_logged
from machiavillager.application.meeting_prompt import build_meeting_prompt
from machiavillager.application.ports import BookStore, GameBridge, MeetingRequest, MeetingWriter
from machiavillager.application.prompt_builder import ProfanityLevel
from machiavillager.domain.protocol import (
    MAX_TIMEOUT_MS,
    PROTOCOL_VERSION,
    DeliverMeetingAction,
    DeliverMeetingArgs,
    MeetingNeededData,
    MeetingNeededEvent,
)
from machiavillager.domain.protocol.common import MAX_MEETING_LINE_LENGTH
from machiavillager.domain.text_clean import speakable

logger = logging.getLogger(__name__)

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
        language: Callable[[], str],
        profanity: Callable[[], ProfanityLevel],
        meetings_per_hour: int,
        book: BookStore | None = None,
    ) -> None:
        self._writer = writer
        self._bridge = bridge
        # Read for the gossip: the Black Book is the only notes store keyed by name.
        self._book = book
        self._new_request_id = new_request_id
        self._read_persona = read_persona
        self._language = language
        self._profanity = profanity
        self._cap = HourlyCap(meetings_per_hour, clock)
        self._in_flight = InFlightGuard[str]()

    async def __call__(self, event: MeetingNeededEvent) -> None:
        meeting_id = event.data.meeting_id

        # Two scripts for one meeting at once would send it twice.
        if meeting_id in self._in_flight:
            logger.info("meeting_needed skipped: in_flight")
            return

        # The cap counts every attempt in the last hour, failed ones too, so the budget holds.
        if not self._cap.try_acquire():
            logger.info("meeting_needed skipped: hourly_cap")
            return

        # Held while the writer runs, so a second event for this meeting is skipped meanwhile.
        with self._in_flight.hold(meeting_id):
            await self._deliver(event.data)

    def _gossip_notes(self, about: str | None) -> list[str] | None:
        """His Black Book notes on the gossiped player, by name; None when no book is open."""

        if about is None or self._book is None:
            return None
        return [text for name, text in self._book.book_entries() if name == about]

    async def _deliver(self, data: MeetingNeededData) -> None:
        """Write the whole talk in one call and send it, only when it passes the checks."""

        messages = build_meeting_prompt(
            self._read_persona(),
            data,
            language=self._language(),
            profanity=self._profanity(),
            gossip_notes=self._gossip_notes(data.gossip_about),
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
        status = await send_logged(self._bridge, action, "meeting")
        if status is None:
            return

        # Only the request id and the status are logged, never the lines.
        logger.info("meeting %s finished: %s", action.request_id, status.status)
