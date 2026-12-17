"""Keeps a rolling summary of each player's older talk, written in the background."""

import asyncio
import logging
from typing import Final

from machiavillager.application.conversation_store import MAX_LINES
from machiavillager.application.ports import SummaryStore, SummaryWriter
from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.application.summary_prompt import clamp_summary, summary_prompt

logger = logging.getLogger(__name__)

# Older lines build up to this many before a write, so the model is not called for every line.
SUMMARY_BATCH: Final = 10
# Most lines one write reads. A world's first write can face a long backlog, and this keeps its
# prompt bounded; the next note takes the rest.
SUMMARY_BATCH_MAX: Final = 40


class RollingSummary:
    """Summarizes a player's lines that have slid out of the prompt window, a batch at a time."""

    def __init__(self, writer: SummaryWriter | None, store: SummaryStore) -> None:
        self._writer = writer
        self._store = store
        # One write at a time. Held here so the task is not dropped while it runs.
        self._task: asyncio.Task[None] | None = None

    def note(self, key: str, name: str) -> None:
        """Called after a line is added for this player; starts a write once a batch is waiting."""

        # Nothing to do without a writer, and nothing starts while a write is still running.
        if self._writer is None or self._in_flight():
            return

        saved = self._store.summary(key)
        after_id = saved[1] if saved is not None else 0
        older = self._store.lines_outside_window(key, after_id, MAX_LINES)
        if len(older) < SUMMARY_BATCH:
            return

        previous = saved[0] if saved is not None else None
        self._task = asyncio.create_task(
            self._write(self._writer, key, name, previous, older[:SUMMARY_BATCH_MAX])
        )

    def _in_flight(self) -> bool:
        return self._task is not None and not self._task.done()

    async def _write(
        self,
        writer: SummaryWriter,
        key: str,
        name: str,
        previous: str | None,
        batch: list[tuple[int, ConversationLine]],
    ) -> None:
        """Run one write as a task that never raises; only the error type is logged."""

        try:
            await self._write_summary(writer, key, name, previous, batch)
        except Exception as error:
            # Type name only: the summary and the player's words stay out of the log.
            logger.warning("rolling summary failed: %s", type(error).__name__)

    async def _write_summary(
        self,
        writer: SummaryWriter,
        key: str,
        name: str,
        previous: str | None,
        batch: list[tuple[int, ConversationLine]],
    ) -> None:
        messages = summary_prompt(name, previous, [line for _, line in batch])
        text = await writer.write_summary(messages)
        summary = clamp_summary(text) if text is not None else None
        if summary is None:
            logger.info("rolling summary not written")
            return

        # The newest id of this batch, so the next write reads only the lines after it.
        self._store.save_summary(key, summary, batch[-1][0])
        logger.info("rolling summary saved: %d lines, %d characters", len(batch), len(summary))
