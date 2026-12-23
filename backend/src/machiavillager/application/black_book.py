"""Keeps his Black Book: one private entry per player, written in batches and sent to the mod."""

import asyncio
import logging
from collections.abc import Callable
from typing import Final

from machiavillager.application.black_book_prompt import book_prompt, clamp_entry
from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.ports import (
    BookStore,
    BookWriter,
    BridgeUnavailable,
    GameBridge,
    MemoryStore,
)
from machiavillager.application.prompt_builder import ProfanityLevel
from machiavillager.domain.debt_rules import item_words
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    BookEntry,
    DeliverBlackBookAction,
    DeliverBlackBookArgs,
)
from machiavillager.domain.protocol.actions import MAX_PENDING, MAX_PENDING_LENGTH

logger = logging.getLogger(__name__)

# The phase used for a player whose game state the backend has never seen.
DEFAULT_PHASE: Final = "partner"
# The mod stores the book at once, so a short wait keeps a silent mod from holding the task.
BOOK_TIMEOUT_MS: Final = 5_000


def pending_texts(texts: list[str]) -> list[str]:
    """The goal texts the book shows: the first five non-empty, each cut to the length limit."""

    return [text[:MAX_PENDING_LENGTH] for text in texts if text][:MAX_PENDING]


class BlackBookKeeper:
    """Counts a player's activity and writes one entry for them once enough has happened."""

    def __init__(
        self,
        writer: BookWriter,
        bridge: GameBridge,
        book: BookStore,
        memories: MemoryStore,
        chat: ConversationStore,
        persona_reader: Callable[[], str],
        clock: Callable[[], float],
        new_request_id: Callable[[], str],
        *,
        language: Callable[[], str],
        profanity: Callable[[], ProfanityLevel],
        every: int = 6,
        min_seconds: float = 300.0,
        pending: Callable[[], list[str]] = lambda: [],
    ) -> None:
        self._pending = pending
        self._writer = writer
        self._bridge = bridge
        self._book = book
        self._memories = memories
        self._chat = chat
        self._persona_reader = persona_reader
        self._clock = clock
        self._new_request_id = new_request_id
        self._language = language
        self._profanity = profanity
        self._every = every
        self._min_seconds = min_seconds

        self._counts: dict[str, int] = {}
        self._names: dict[str, str] = {}
        self._phases: dict[str, str] = {}
        self._last_at: dict[str, float] = {}
        # One write at a time. Held here so the task is not dropped while it runs.
        self._task: asyncio.Task[None] | None = None

    def note(self, player_uuid: str, name: str, phase: str | None) -> None:
        """Count one thing that happened with a player; start a write when the batch is full."""

        player = str(player_uuid)
        self._names[player] = name
        # A game event has no phase, so it keeps the last phase seen for this player.
        if phase is not None:
            self._phases[player] = phase
        self._counts[player] = self._counts.get(player, 0) + 1

        # Nothing starts while a write runs; the next note after it finishes is the one that counts.
        if self._counts[player] < self._every or self._in_flight():
            return
        last_at = self._last_at.get(player)
        if last_at is not None and self._clock() - last_at < self._min_seconds:
            return
        self._task = asyncio.create_task(self._write(player))

    def _in_flight(self) -> bool:
        return self._task is not None and not self._task.done()

    def forget(self) -> None:
        """Drop every count and timer: a wiped world starts counting from zero."""

        self._counts.clear()
        self._names.clear()
        self._phases.clear()
        self._last_at.clear()

    async def _write(self, player: str) -> None:
        """Run one write as a task that never raises; only the error type is logged."""

        try:
            await self._write_entry(player)
        except Exception as error:
            # Type name only: the entry text and the player's words stay out of the log.
            logger.warning("black book failed: %s", type(error).__name__)

    async def _write_entry(self, player: str) -> None:
        name = self._names[player]
        phase = self._phases.get(player, DEFAULT_PHASE)
        lines = self._chat.recent(f"player:{player}", self._clock())
        notes = [(memory.key, memory.text) for memory in self._memories.list(player)]
        messages = book_prompt(
            self._persona_reader(),
            phase,
            name,
            notes,
            lines,
            self._requests(name),
            language=self._language(),
            profanity=self._profanity(),
            heard=[(item.source, item.text) for item in self._memories.hearsay(name)],
        )

        text = await self._writer.write_entry(messages)
        entry = clamp_entry(text) if text is not None else None
        if entry is None:
            logger.info("black book entry not written")
            return

        self._book.save_book_entry(player, name, entry)
        # Counted again only once an entry is saved, so a failed write is tried on the next note.
        self._counts[player] = 0
        self._last_at[player] = self._clock()
        await self._send_book()

    def _requests(self, name: str) -> list[str]:
        """The requests made of the player as exact numbers with their status, for the prompt."""

        return [
            f"{paid} of {amount} {item_words(item)}: {status}"
            for item, amount, paid, status in self._memories.request_history(name)
        ]

    async def _send_book(self) -> None:
        """Send every entry of the book; the mod replaces the one it carries."""

        entries = [
            BookEntry(player_name=name, text=text) for name, text in self._book.book_entries()
        ]
        action = DeliverBlackBookAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=self._new_request_id(),
            action="deliver_black_book",
            args=DeliverBlackBookArgs(entries=entries, pending=pending_texts(self._pending())),
            timeout_ms=BOOK_TIMEOUT_MS,
        )
        try:
            status = await self._bridge.request(action)
        except BridgeUnavailable:
            # The entry is already saved, so the next book that reaches the mod carries it.
            logger.info("black book not sent: no mod is connected")
            return
        logger.info("black book sent: %s", status.status)
