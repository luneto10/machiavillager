"""Keeps the Gazette of the Empire: while he rules, one edition per finished day with events."""

import asyncio
import logging
from collections.abc import Callable
from typing import Final

from machiavillager.application.gazette_prompt import (
    gazette_prompt,
    gazette_sections,
    gives_away,
    traitor_notice,
)
from machiavillager.application.ports import (
    BridgeUnavailable,
    GameBridge,
    GazetteStore,
    GazetteWriter,
)
from machiavillager.application.prompt_builder import ProfanityLevel
from machiavillager.domain.debt_rules import item_words
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    DeliverGazetteAction,
    DeliverGazetteArgs,
    GazetteSection,
)

logger = logging.getLogger(__name__)

# The phases in which he holds a village and prints a paper.
RULING_PHASES: Final = frozenset({"regime", "war"})
# After a failed write the keeper waits this long before asking again.
RETRY_SECONDS: Final = 300.0
GAZETTE_TIMEOUT_MS: Final = 5_000


class GazetteKeeper:
    """Writes the edition of the last finished day, one run at a time, and sends it."""

    def __init__(
        self,
        writer: GazetteWriter,
        bridge: GameBridge,
        store: GazetteStore,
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
        self._store = store
        self._persona_reader = persona_reader
        self._current_day = current_day
        self._clock = clock
        self._new_request_id = new_request_id
        self._language = language
        self._profanity = profanity

        # Earliest time a new run may start after a failure; None until one fails.
        self._retry_at: float | None = None
        # An edition that was saved but found no mod to take it.
        self._unsent: tuple[int, int, list[GazetteSection]] | None = None
        # One run at a time. Held here so the task is not dropped while it runs.
        self._task: asyncio.Task[None] | None = None

    def check(self, phase: str | None) -> None:
        """Start a run when he rules and there is an edition to write or to send. Never waits."""

        # Some events carry no phase; the next chat line brings one.
        if phase not in RULING_PHASES:
            return
        if self._task is not None and not self._task.done():
            return
        if self._retry_at is not None and self._clock() < self._retry_at:
            return
        today = self._current_day()
        if today is None:
            return
        due = self._store.gazette_due(today)
        if due is None and self._unsent is None:
            return
        self._task = asyncio.create_task(self._run(due))

    def forget(self) -> None:
        """Drop the retry timer and the waiting edition: the world was wiped."""

        self._retry_at = None
        self._unsent = None

    async def _run(self, due: tuple[int, str] | None) -> None:
        """Write the due edition, then send the newest one. Never raises."""

        try:
            if due is not None:
                await self._write(*due)
            if self._unsent is not None:
                await self._send(*self._unsent)
        except Exception as error:
            # Type name only: the edition stays out of the log.
            logger.warning("gazette failed: %s", type(error).__name__)

    async def _write(self, day: int, events: str) -> None:
        debts = [
            f"{goal.player} owes {goal.amount} {item_words(goal.item)}"
            for goal in self._store.active_goals()
            if goal.item is not None and goal.player is not None
        ]
        heard = self._store.overheard(day)
        draft = await self._writer.write_edition(
            gazette_prompt(
                self._persona_reader(),
                day,
                events,
                debts,
                language=self._language(),
                profanity=self._profanity(),
                overheard=[line for _, line in heard],
            )
        )
        sections = []
        if draft is not None:
            # With nothing overheard there is no source, whatever the model wrote.
            source = draft.source if heard else ""
            if gives_away(source, heard):
                logger.info("gazette source left out: it would give the player away")
                source = ""
            sections = gazette_sections(
                draft.front,
                draft.palace,
                draft.wanted,
                has_debts=bool(debts),
                source=source,
                traitors=traitor_notice(events, self._language()),
            )
        if not sections:
            logger.info("gazette edition not written")
            self._retry_at = self._clock() + RETRY_SECONDS
            return
        edition = self._store.save_gazette(day)
        # The world closed while the model was writing: there is no edition to number or send.
        if edition < 1:
            return
        self._unsent = (day, edition, sections)

    async def _send(self, day: int, edition: int, sections: list[GazetteSection]) -> None:
        action = DeliverGazetteAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=self._new_request_id(),
            action="deliver_gazette",
            args=DeliverGazetteArgs(day=day, edition=edition, sections=sections),
            timeout_ms=GAZETTE_TIMEOUT_MS,
        )
        try:
            status = await self._bridge.request(action)
        except BridgeUnavailable:
            logger.info("gazette not sent: no mod is connected")
            return
        self._unsent = None
        logger.info("gazette sent: %s", status.status)
