"""LLM adapter: writes lines in one call, through its own provider fallback chain.

A call writes one pool, or, for a key with an affinity band, the lines of all five bands at once.
"""

import logging
from collections.abc import Callable
from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.game_settings import GameSettings
from machiavillager.application.line_batch_prompt import (
    build_band_batch_prompt,
    build_batch_prompt,
)
from machiavillager.domain.npc_state import BAND_NAMES
from machiavillager.domain.protocol import LineKind
from machiavillager.domain.protocol.common import (
    NpcBand,
    NpcMood,
    NpcPhase,
    NpcSituation,
    ProfanityLevel,
)
from machiavillager.domain.text_clean import speakable
from machiavillager.infrastructure.llm_chain import ChainWriter, Pair
from machiavillager.infrastructure.persona import read_persona
from machiavillager.infrastructure.settings import Settings

logger = logging.getLogger(__name__)

BATCH_TOOL_NAME: Final = "deliver_lines"
BATCH_TOOL_DESCRIPTION: Final = "Deliver a batch of lines he says, for one kind, phase and mood."
BAND_TOOL_NAME: Final = "deliver_band_lines"
BAND_TOOL_DESCRIPTION: Final = (
    "Deliver the lines he says, for one kind, phase and mood, in five buckets, one per band."
)
BAND_FIELD_DESCRIPTION: Final = (
    "The lines he says to a player in this bucket: one item per line, using only the placeholders "
    "{player}, {x} and {z} in braces."
)


class BatchOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    lines: list[str] = Field(
        min_length=1,
        description=(
            "The batch: one item per line he says out loud. Only the placeholders {player}, {x} "
            "and {z} may use braces; any other brace is refused."
        ),
    )


class BandBatchOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.
    # One field per band, named after it, so the model fills each bucket by its name.

    despised: list[str] = Field(min_length=1, description=BAND_FIELD_DESCRIPTION)
    distrusted: list[str] = Field(min_length=1, description=BAND_FIELD_DESCRIPTION)
    neutral: list[str] = Field(min_length=1, description=BAND_FIELD_DESCRIPTION)
    liked: list[str] = Field(min_length=1, description=BAND_FIELD_DESCRIPTION)
    adored: list[str] = Field(min_length=1, description=BAND_FIELD_DESCRIPTION)


def _empty_bands() -> dict[NpcBand, list[str]]:
    """Five empty buckets: the answer when no model gave a usable batch."""

    return {band: [] for band in BAND_NAMES}


class BandChain(ChainWriter[BandBatchOutput]):
    """Writes all five bands in one call, with the batch models in their order."""

    log_name = "LLM band batch"
    failure_outcome = "no lines written"

    def __init__(self, pairs: list[Pair], *, timeout_seconds: float, max_tokens: int) -> None:
        # Its own output type, so the five buckets come back as five named fields.
        super().__init__(
            pairs,
            BandBatchOutput,
            BAND_TOOL_NAME,
            BAND_TOOL_DESCRIPTION,
            timeout_seconds=timeout_seconds,
            max_tokens=max_tokens,
        )


class LlmBatchWriter(ChainWriter[BatchOutput]):
    """Writes one batch with the first model in the batch chain that answers in time."""

    log_name = "LLM batch"
    failure_outcome = "no lines written"

    def __init__(
        self,
        pairs: list[Pair],
        *,
        timeout_seconds: float,
        max_tokens: int,
        language: Callable[[], str],
        profanity: Callable[[], ProfanityLevel],
        batch_size: int,
        band_batch_size: int,
        read_persona: Callable[[], str] = read_persona,
    ) -> None:
        super().__init__(
            pairs,
            BatchOutput,
            BATCH_TOOL_NAME,
            BATCH_TOOL_DESCRIPTION,
            timeout_seconds=timeout_seconds,
            max_tokens=max_tokens,
        )
        self._language = language
        self._profanity = profanity
        self._batch_size = batch_size
        self._band_batch_size = band_batch_size
        self._read_persona = read_persona

        # The banded call has its own output type, so it gets its own chain over the same models.
        self._bands = BandChain(pairs, timeout_seconds=timeout_seconds, max_tokens=max_tokens)

    @classmethod
    def from_settings(cls, settings: Settings, game_settings: GameSettings) -> "LlmBatchWriter":
        """Build the batch chain from settings. Pairs whose provider has no key are skipped."""

        pairs = cls.pairs_from_settings(settings, settings.llm_chain_batch)
        return cls(
            pairs,
            timeout_seconds=settings.llm_batch_timeout_seconds,
            max_tokens=settings.llm_batch_max_tokens,
            language=game_settings.language,
            profanity=game_settings.profanity,
            batch_size=settings.lines_batch_size,
            band_batch_size=settings.lines_band_batch_size,
        )

    async def write_batch(
        self,
        kind: LineKind,
        phase: NpcPhase,
        mood: NpcMood,
        band: NpcBand | None = None,
        situation: NpcSituation | None = None,
    ) -> list[str]:
        """Return the raw lines of one batch. [] when every model fails or none has a key."""

        return await self._guarded(self._answer(kind, phase, mood, band, situation), fallback=[])

    async def write_band_batch(
        self, kind: LineKind, phase: NpcPhase, mood: NpcMood
    ) -> dict[NpcBand, list[str]]:
        """Return the lines of all five bands from one call; five [] when every model fails."""

        return await self._guarded(self._answer_bands(kind, phase, mood), fallback=_empty_bands())

    async def _answer(
        self,
        kind: LineKind,
        phase: NpcPhase,
        mood: NpcMood,
        band: NpcBand | None,
        situation: NpcSituation | None,
    ) -> list[str]:
        """Try the batch models in order and return the first batch that answers."""

        # Without a model there is nothing to ask; from_settings already logged the skipped pairs.
        if not self._routes:
            return []

        messages = build_batch_prompt(
            self._read_persona(),
            kind,
            phase,
            mood,
            language=self._language(),
            profanity=self._profanity(),
            count=self._batch_size,
            band=band,
            situation=situation,
        )

        answer = await self._ask(messages)
        if answer is None:
            return []

        # Emoji are removed here too, so a stored line is never read aloud with one.
        lines = speakable(answer.output.lines)

        # The count is logged, never the text: the lines are checked again by the use case.
        logger.info(
            "LLM batch from %s in %d ms, %d lines",
            answer.label,
            round(answer.elapsed_ms),
            len(lines),
        )
        return lines

    async def _answer_bands(
        self, kind: LineKind, phase: NpcPhase, mood: NpcMood
    ) -> dict[NpcBand, list[str]]:
        """Try the batch models in order; the first answer that parses gives all five bands."""

        if not self._bands.has_models:
            return _empty_bands()

        messages = build_band_batch_prompt(
            self._read_persona(),
            kind,
            phase,
            mood,
            language=self._language(),
            profanity=self._profanity(),
            count_per_band=self._band_batch_size,
        )

        answer = await self._bands._ask(messages)
        if answer is None:
            return _empty_bands()

        # Emoji are removed from every bucket, as in a single batch.
        lines = {band: speakable(getattr(answer.output, band)) for band in BAND_NAMES}

        # Counts only, per band: the lines are checked again by the use case.
        counts = ", ".join(f"{band} {len(lines[band])}" for band in BAND_NAMES)
        logger.info(
            "LLM band batch from %s in %d ms, lines: %s",
            answer.label,
            round(answer.elapsed_ms),
            counts,
        )
        return lines
