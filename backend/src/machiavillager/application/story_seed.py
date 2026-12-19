"""Writes each world's secret story once, the first time the world is open, and keeps it."""

import asyncio
import logging
import random
from collections.abc import Callable
from typing import Final

from machiavillager.application.ports import StoryStore, StoryWriter
from machiavillager.application.story_seed_prompt import clamp_story_seed, story_seed_prompt
from machiavillager.domain.story_seed import roll_ingredients

logger = logging.getLogger(__name__)

# After a failed write the keeper waits this long, so a dead model is not asked on every chat line.
RETRY_SECONDS: Final = 300.0


class StoryKeeper:
    """Asks the model for the story of a world that has none yet. Never raises."""

    def __init__(
        self,
        writer: StoryWriter,
        store: StoryStore,
        persona_reader: Callable[[], str],
        clock: Callable[[], float],
        *,
        language: Callable[[], str],
        rng: random.Random | None = None,
    ) -> None:
        self._writer = writer
        self._store = store
        self._persona_reader = persona_reader
        self._clock = clock
        self._language = language
        self._rng = rng or random.Random()
        self._retry_at: float | None = None
        # Held here so the task is not dropped while it runs.
        self._task: asyncio.Task[None] | None = None

    def check(self) -> None:
        """Start the write when the world has no story. Never waits; the run is a task."""

        if self._store.story_seed() is not None:
            return
        if self._task is not None and not self._task.done():
            return
        if self._retry_at is not None and self._clock() < self._retry_at:
            return
        self._task = asyncio.create_task(self._run())

    def forget(self) -> None:
        """Drop the retry timer: a wiped world writes a new story at once."""

        self._retry_at = None

    async def _run(self) -> None:
        try:
            messages = story_seed_prompt(
                roll_ingredients(self._rng), self._persona_reader(), self._language()
            )
            text = await self._writer.write_seed(messages)
            seed = None if text is None else clamp_story_seed(text)
            if seed is None:
                logger.info("story seed not written")
                self._retry_at = self._clock() + RETRY_SECONDS
                return
            self._store.save_story_seed(seed)
        except Exception as error:
            # Type name only: the story text stays out of the log.
            logger.warning("story seed failed: %s", type(error).__name__)
