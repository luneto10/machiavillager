"""LLM adapter: invents the name of one new soldier with the cheap batch chain."""

import logging
from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.protocol.actions import MAX_SOLDIER_NAME_LENGTH
from machiavillager.domain.text_clean import speakable
from machiavillager.infrastructure.llm_chain import ChainWriter, Pair
from machiavillager.infrastructure.settings import Settings

logger = logging.getLogger(__name__)

NAME_TOOL_NAME: Final = "deliver_soldier_name"
NAME_TOOL_DESCRIPTION: Final = "Deliver the name he gives one new soldier of his army."


class SoldierNameOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    name: str = Field(
        description=f"The soldier's name, at most {MAX_SOLDIER_NAME_LENGTH} characters, no emoji.",
    )


class LlmSoldierNamer(ChainWriter[SoldierNameOutput]):
    """Names one soldier with the first model in the batch chain that answers in time."""

    log_name = "LLM soldier name"
    failure_outcome = "no name written"

    def __init__(self, pairs: list[Pair], *, timeout_seconds: float, max_tokens: int) -> None:
        super().__init__(
            pairs,
            SoldierNameOutput,
            NAME_TOOL_NAME,
            NAME_TOOL_DESCRIPTION,
            timeout_seconds=timeout_seconds,
            max_tokens=max_tokens,
        )

    @classmethod
    def from_settings(cls, settings: Settings) -> "LlmSoldierNamer":
        """Build the batch chain from settings. Pairs whose provider has no key are skipped."""

        return cls(
            cls.pairs_from_settings(settings, settings.llm_chain_batch),
            timeout_seconds=settings.llm_batch_timeout_seconds,
            max_tokens=settings.llm_batch_max_tokens,
        )

    async def write_name(self, messages: list[PromptMessage]) -> str | None:
        """Return the name. None when every model fails or none has a key."""

        return await self._guarded(self._answer(messages), fallback=None)

    async def _answer(self, messages: list[PromptMessage]) -> str | None:
        # Without a model there is nothing to ask; from_settings already logged the skipped pairs.
        if not self._routes:
            return None

        answer = await self._ask(messages)
        if answer is None:
            return None

        cleaned = speakable([answer.output.name])
        if not cleaned:
            return None

        logger.info("LLM soldier name from %s in %d ms", answer.label, round(answer.elapsed_ms))
        return cleaned[0]
