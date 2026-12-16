"""LLM adapter: writes one batch of lines in one call, through its own provider fallback chain."""

import logging
from collections.abc import Callable
from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.line_batch_prompt import build_batch_prompt
from machiavillager.application.prompt_builder import ProfanityLevel
from machiavillager.domain.protocol import LineKind
from machiavillager.domain.protocol.common import NpcBand, NpcMood, NpcPhase
from machiavillager.domain.text_clean import speakable
from machiavillager.infrastructure.llm_chain import ChainWriter, Pair
from machiavillager.infrastructure.persona import read_persona
from machiavillager.infrastructure.settings import Settings

logger = logging.getLogger(__name__)

BATCH_TOOL_NAME: Final = "deliver_lines"
BATCH_TOOL_DESCRIPTION: Final = "Deliver a batch of lines he says, for one kind, phase and mood."


class BatchOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    lines: list[str] = Field(
        min_length=1,
        description=(
            "The batch: one item per line he says out loud. Only the placeholders {player}, {x} "
            "and {z} may use braces; any other brace is refused."
        ),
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
        language: str,
        profanity: ProfanityLevel,
        batch_size: int,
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
        self._read_persona = read_persona

    @classmethod
    def from_settings(cls, settings: Settings) -> "LlmBatchWriter":
        """Build the batch chain from settings. Pairs whose provider has no key are skipped."""

        return cls(
            cls.pairs_from_settings(settings, settings.llm_chain_batch),
            timeout_seconds=settings.llm_batch_timeout_seconds,
            max_tokens=settings.llm_batch_max_tokens,
            language=settings.lines_language,
            profanity=settings.profanity,
            batch_size=settings.lines_batch_size,
        )

    async def write_batch(
        self, kind: LineKind, phase: NpcPhase, mood: NpcMood, band: NpcBand | None = None
    ) -> list[str]:
        """Return the raw lines of one batch. [] when every model fails or none has a key."""

        return await self._guarded(self._answer(kind, phase, mood, band), fallback=[])

    async def _answer(
        self, kind: LineKind, phase: NpcPhase, mood: NpcMood, band: NpcBand | None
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
            language=self._language,
            profanity=self._profanity,
            count=self._batch_size,
            band=band,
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
