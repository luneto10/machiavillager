"""LLM adapter: writes the rolling summary of older talk with the cheap batch chain."""

import logging
from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.text_clean import speakable
from machiavillager.infrastructure.llm_chain import ChainWriter, Pair
from machiavillager.infrastructure.settings import Settings

logger = logging.getLogger(__name__)

SUMMARY_TOOL_NAME: Final = "deliver_summary"
SUMMARY_TOOL_DESCRIPTION: Final = "Deliver your private summary of your past with a player."


class SummaryOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    summary: str = Field(
        description=(
            "Your private summary of everything older with this player, in third person about "
            "them and first person about you, at most 600 characters."
        ),
    )


class LlmSummaryWriter(ChainWriter[SummaryOutput]):
    """Writes one rolling summary with the first model in the batch chain that answers in time."""

    log_name = "LLM summary"
    failure_outcome = "no summary written"

    def __init__(self, pairs: list[Pair], *, timeout_seconds: float, max_tokens: int) -> None:
        super().__init__(
            pairs,
            SummaryOutput,
            SUMMARY_TOOL_NAME,
            SUMMARY_TOOL_DESCRIPTION,
            timeout_seconds=timeout_seconds,
            max_tokens=max_tokens,
        )

    @classmethod
    def from_settings(cls, settings: Settings) -> "LlmSummaryWriter":
        """Build the batch chain from settings. Pairs whose provider has no key are skipped."""

        # A summary is a batch job, so it shares the batch chain and its limits, like the book.
        return cls(
            cls.pairs_from_settings(settings, settings.llm_chain_batch),
            timeout_seconds=settings.llm_batch_timeout_seconds,
            max_tokens=settings.llm_batch_max_tokens,
        )

    async def write_summary(self, messages: list[PromptMessage]) -> str | None:
        """Return the summary text. None when every model fails or none has a key."""

        return await self._guarded(self._answer(messages), fallback=None)

    async def _answer(self, messages: list[PromptMessage]) -> str | None:
        """Try the models in order and return the first summary that answers."""

        # Without a model there is nothing to ask; from_settings already logged the skipped pairs.
        if not self._routes:
            return None

        answer = await self._ask(messages)
        if answer is None:
            return None

        # Emoji are removed here too, so a stored summary is never read aloud with one.
        cleaned = speakable([answer.output.summary])
        if not cleaned:
            return None

        # The model and the length are logged, never the text: the summary is private.
        logger.info(
            "LLM summary from %s in %d ms, %d characters",
            answer.label,
            round(answer.elapsed_ms),
            len(cleaned[0]),
        )
        return cleaned[0]
