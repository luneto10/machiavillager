"""Keeps his Emperor's Diary: one entry per finished game day, written from that day's chronicle."""

import asyncio
import logging
from collections.abc import Callable
from typing import Final

from machiavillager.application.diary_prompt import clamp_diary_entry, diary_prompt
from machiavillager.application.ports import BridgeUnavailable, DiaryStore, DiaryWriter, GameBridge
from machiavillager.application.prompt_builder import ProfanityLevel
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    DeliverDiaryAction,
    DeliverDiaryArgs,
    DiaryEntry,
)

logger = logging.getLogger(__name__)

# A run writes at most this many days, so one run never holds the model for long.
DAYS_PER_RUN: Final = 5
# After a failed write the keeper waits this long before asking again, so a dead model is not
# asked on every chat line.
RETRY_SECONDS: Final = 300.0
# The mod stores the diary at once, so a short wait keeps a silent mod from holding the task.
DIARY_TIMEOUT_MS: Final = 5_000


class DiaryKeeper:
    """Writes the entries of finished days, one run at a time, and sends the whole diary."""

    def __init__(
        self,
        writer: DiaryWriter,
        bridge: GameBridge,
        diary: DiaryStore,
        persona_reader: Callable[[], str],
        current_day: Callable[[], int | None],
        clock: Callable[[], float],
        new_request_id: Callable[[], str],
        *,
        language: Callable[[], str],
        profanity: Callable[[], ProfanityLevel],
    ) -> None:
        self._writer = writer
        self._bridge = bridge
        self._diary = diary
        self._persona_reader = persona_reader
        self._current_day = current_day
        self._clock = clock
        self._new_request_id = new_request_id
        self._language = language
        self._profanity = profanity

        # Earliest time a new run may start after a failure; None until one fails.
        self._retry_at: float | None = None
        # One run at a time. Held here so the task is not dropped while it runs.
        self._task: asyncio.Task[None] | None = None

    def check(self) -> None:
        """Start a run when a finished day has events and no entry yet. Never waits, never calls
        the model itself: the run is a task, and nothing is written when nothing is new."""

        if self._in_flight():
            return
        if self._retry_at is not None and self._clock() < self._retry_at:
            return
        today = self._current_day()
        if today is None:
            return
        days = self._diary.days_to_write(today, DAYS_PER_RUN)
        if not days:
            return
        self._task = asyncio.create_task(self._run(days))

    def _in_flight(self) -> bool:
        return self._task is not None and not self._task.done()

    def forget(self) -> None:
        """Drop the retry timer: a wiped world starts writing from its first day."""

        self._retry_at = None

    async def _run(self, days: list[tuple[int, str]]) -> None:
        """Write the days in order, then send the whole diary. Never raises."""

        try:
            saved = await self._write_days(days)
            if saved:
                await self._send_diary()
        except Exception as error:
            # Type name only: the entry text stays out of the log.
            logger.warning("diary failed: %s", type(error).__name__)

    async def _write_days(self, days: list[tuple[int, str]]) -> bool:
        """Write each day's entry; stop at the first failure. True when any entry was saved."""

        saved = False
        for day, events in days:
            messages = diary_prompt(
                self._persona_reader(),
                day,
                events,
                language=self._language(),
                profanity=self._profanity(),
            )
            text = await self._writer.write_entry(messages)
            entry = clamp_diary_entry(text) if text is not None else None
            if entry is None:
                logger.info("diary entry not written")
                self._retry_at = self._clock() + RETRY_SECONDS
                return saved
            self._diary.save_diary_entry(day, entry)
            saved = True
        return saved

    async def _send_diary(self) -> None:
        """Send every entry of the diary; the mod replaces the one it carries."""

        entries = [DiaryEntry(day=day, text=text) for day, text in self._diary.diary_entries()]
        action = DeliverDiaryAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=self._new_request_id(),
            action="deliver_diary",
            args=DeliverDiaryArgs(entries=entries),
            timeout_ms=DIARY_TIMEOUT_MS,
        )
        try:
            status = await self._bridge.request(action)
        except BridgeUnavailable:
            # The entries are already saved, so the next diary that reaches the mod carries them.
            logger.info("diary not sent: no mod is connected")
            return
        logger.info("diary sent: %s", status.status)
