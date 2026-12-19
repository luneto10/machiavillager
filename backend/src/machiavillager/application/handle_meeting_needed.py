"""Answers one meeting_needed event: writes the whole talk in one call, sent as deliver_meeting."""

import logging
import re
import time
from collections import deque
from collections.abc import Callable
from typing import Final

from machiavillager.application.attempt_guard import HourlyCap, InFlightGuard
from machiavillager.application.conversation_store import NPC_SPEAKER
from machiavillager.application.debt_tracking import track_debt
from machiavillager.application.delivery import send_logged
from machiavillager.application.meeting_news import news_facts
from machiavillager.application.meeting_prompt import build_meeting_prompt
from machiavillager.application.player_thread import PlayerThread
from machiavillager.application.ports import (
    BookStore,
    GameBridge,
    MeetingRequest,
    MeetingWriter,
    MemoryStore,
)
from machiavillager.application.prompt_builder import ConversationLine, ProfanityLevel
from machiavillager.domain.debt_rules import item_words, request_days
from machiavillager.domain.protocol import (
    MAX_TIMEOUT_MS,
    PROTOCOL_VERSION,
    DeliverMeetingAction,
    DeliverMeetingArgs,
    MeetingNeededData,
    MeetingNeededEvent,
)
from machiavillager.domain.protocol.common import MAX_MEETING_LINE_LENGTH
from machiavillager.domain.story import CHRONICLE_DAYS
from machiavillager.domain.text_clean import speakable

logger = logging.getLogger(__name__)

# The script is plain spoken text: no placeholder braces reach the mod's speech.
BRACES: Final = ("{", "}")


def _mentions_number(line: str, number: int) -> bool:
    """Whether the exact decimal number appears in the line, not as part of a longer one."""

    # A digit or a minus sign next to it would make a different number, so that match is refused.
    return re.search(rf"(?<![\d-]){re.escape(str(number))}(?!\d)", line) is not None


def checked_lines(data: MeetingNeededData, raw: list[str], days: int | None) -> list[str] | None:
    """The talk's lines when all pass the rules, or None when the whole script is refused.

    days is the effective days of the request, or None when the talk asks none.
    """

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

    # The request line must carry its amount and its days, or the player hears another deadline.
    if data.request is not None:
        request_line = cleaned[data.topics.index("request")]
        if not (
            _mentions_number(request_line, data.request.amount)
            and days is not None
            and _mentions_number(request_line, days)
        ):
            logger.info(
                "meeting %s refused: the request line lacks its amount or days", data.meeting_id
            )
            return None
    return cleaned


# The last openings are handed to the next talk as lines not to copy.
OPENINGS_KEPT: Final = 3
OPENING_KEPT_CHARS: Final = 60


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
        memories: MemoryStore | None = None,
        thread: PlayerThread | None = None,
    ) -> None:
        self._writer = writer
        self._bridge = bridge
        # Read for the gossip: the Black Book is the only notes store keyed by name.
        self._book = book
        # Where a request the talk asks for is written, so it exists like one made in chat.
        self._memories = memories
        self._new_request_id = new_request_id
        self._read_persona = read_persona
        # The thread he shares with each player: it reaches the talk, and the talk joins it.
        self._thread = thread or PlayerThread(None, clock)
        self._openings: deque[str] = deque(maxlen=OPENINGS_KEPT)
        self._closings: deque[str] = deque(maxlen=OPENINGS_KEPT)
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

    def _epithet_of(self, name: str | None) -> tuple[str, str | None] | None:
        """The name he gives this player, as (text, previous); None when he has none or no store."""

        if name is None or self._memories is None:
            return None
        found = self._memories.epithet(name)
        return None if found is None else (found.text, found.previous)

    def _news(self) -> list[str]:
        """A few real events of the chronicle for him to mention; none when memory is off."""

        if self._memories is None:
            return []
        return news_facts(self._memories.chronicle_recent(CHRONICLE_DAYS))

    def _gossip_notes(self, about: str | None) -> list[str] | None:
        """His Black Book notes on the gossiped player, by name; None when no book is open."""

        if about is None or (self._book is None and self._memories is None):
            return None
        notes = []
        if self._book is not None:
            notes = [text for name, text in self._book.book_entries() if name == about]
        # What others told him about the target is gossip too, sourced as the talk should name it.
        if self._memories is not None:
            notes += [
                f"{item.source or 'someone'} said {about} {item.text}."
                for item in self._memories.hearsay(about)
            ]
        return notes

    async def _deliver(self, data: MeetingNeededData) -> None:
        """Write the whole talk in one call and send it, only when it passes the checks."""

        # A request needs a store to live in and no open request for the same player. When it
        # cannot be opened the talk still goes out: the request line becomes a plain remark on
        # the empire, so the mod never falls back to its canned talk for this reason.
        if data.request is not None and not self._can_open_request(data.player_name):
            logger.info("meeting %s: the request becomes a plain remark", data.meeting_id)
            data = data.model_copy(update={"request": None})

        # The shape is logged, never the lines.
        news = self._news()
        # News lines include the header, so none means an empty chronicle or memory off.
        logger.info(
            "meeting %s format=%s topics=%s news=%d",
            data.meeting_id,
            data.format,
            data.topics,
            max(len(news) - 1, 0),
        )

        messages = build_meeting_prompt(
            self._read_persona(),
            data,
            language=self._language(),
            profanity=self._profanity(),
            gossip_notes=self._gossip_notes(data.gossip_about),
            epithet=self._epithet_of(data.player_name),
            gossip_epithet=self._epithet_of(data.gossip_about),
            recent_openings=list(self._openings),
            recent_closings=list(self._closings),
            history=self._thread.recent(data.player_uuid),
            summary=self._thread.summary(data.player_uuid),
            news=news,
        )

        # The writer does not raise for provider problems; this guards against anything else.
        try:
            draft = await self._writer.write_meeting(MeetingRequest(messages=messages))
        except Exception as error:
            # Type name only: the error text can hold provider details.
            logger.warning("meeting %s writer failed: %s", data.meeting_id, type(error).__name__)
            return

        days = (
            None if data.request is None else request_days(data.request.amount, draft.request_days)
        )
        lines = checked_lines(data, draft.lines, days)
        if lines is None:
            return

        # A request is written and tracked before the talk goes out, so the talk never promises a
        # request the game does not hold.
        if (
            data.request is not None
            and days is not None
            and not await self._open_request(data, days)
        ):
            return

        # What he opened with is remembered, so the next talk opens differently.
        self._openings.append(lines[0][:OPENING_KEPT_CHARS])
        self._closings.append(lines[-1][:OPENING_KEPT_CHARS])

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

        # What he said joins the thread, so the next chat or meeting builds on it.
        self._thread.add(
            data.player_uuid,
            data.player_name,
            *(ConversationLine(NPC_SPEAKER, text, from_npc=True) for text in lines),
        )

        # Only the request id and the status are logged, never the lines.
        logger.info("meeting %s finished: %s", action.request_id, status.status)

    def _can_open_request(self, player: str) -> bool:
        """Whether a request may be written for this player: a store is open, none is still owed."""

        if self._memories is None:
            return False
        return not any(
            goal.player == player and goal.item is not None
            for goal in self._memories.active_goals()
        )

    async def _open_request(self, data: MeetingNeededData, days: int) -> bool:
        """Write the request as a goal, then ask the mod to track it. False when either fails."""

        ask = data.request
        if ask is None or self._memories is None:
            return False
        made = self._memories.set_goal(
            f"{item_words(ask.item)} for the village", data.player_name, ask.item, ask.amount
        )
        if made.goal_id is None:
            logger.info("meeting %s refused: the request was not written", data.meeting_id)
            return False

        refusal = await track_debt(
            self._bridge,
            self._new_request_id(),
            made.goal_id,
            data.player_name,
            ask.item,
            ask.amount,
            days,
        )
        tracked = refusal is None
        today = self._memories.last_day()
        if tracked and today is not None:
            self._memories.set_due_day(made.goal_id, today + days)
        if not tracked:
            # A request the game refuses is dropped, as a chat request is.
            self._memories.discard_goal(made.goal_id)
            logger.info("meeting %s refused: %s", data.meeting_id, refusal)
        return tracked
