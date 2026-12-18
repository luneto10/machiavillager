"""LLM adapter: writes one entry of his Emperor's Diary with the cheap batch chain."""

import logging
from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.protocol.actions import MAX_DIARY_ENTRY_LENGTH
from machiavillager.domain.text_clean import speakable
from machiavillager.infrastructure.llm_chain import ChainWriter, Pair
from machiavillager.infrastructure.settings import Settings

logger = logging.getLogger(__name__)

DIARY_TOOL_NAME: Final = "deliver_diary_entry"
DIARY_TOOL_DESCRIPTION: Final = (
    "Deliver one entry of his Emperor's Diary: what he wrote about one game day."
)


class DiaryEntryOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    entry: str = Field(
        description=(
            f"His diary entry for the day, in his voice, at most {MAX_DIARY_ENTRY_LENGTH} "
            "characters, no emoji."
        ),
    )


class LlmDiaryWriter(ChainWriter[DiaryEntryOutput]):
    """Writes one diary entry with the first model in the batch chain that answers in time."""

    log_name = "LLM diary"
    failure_outcome = "no entry written"

    def __init__(self, pairs: list[Pair], *, timeout_seconds: float, max_tokens: int) -> None:
        super().__init__(
            pairs,
            DiaryEntryOutput,
            DIARY_TOOL_NAME,
            DIARY_TOOL_DESCRIPTION,
            timeout_seconds=timeout_seconds,
            max_tokens=max_tokens,
        )

    @classmethod
    def from_settings(cls, settings: Settings) -> "LlmDiaryWriter":
        """Build the batch chain from settings. Pairs whose provider has no key are skipped."""

        # The diary is a batch job, so it shares the batch chain and its limits, like the book.
        return cls(
            cls.pairs_from_settings(settings, settings.llm_chain_batch),
            timeout_seconds=settings.llm_batch_timeout_seconds,
            max_tokens=settings.llm_batch_max_tokens,
        )

    async def write_entry(self, messages: list[PromptMessage]) -> str | None:
        """Return the entry text. None when every model fails or none has a key."""

        return await self._guarded(self._answer(messages), fallback=None)

    async def _answer(self, messages: list[PromptMessage]) -> str | None:
        """Try the models in order and return the first entry that answers."""

        # Without a model there is nothing to ask; from_settings already logged the skipped pairs.
        if not self._routes:
            return None

        answer = await self._ask(messages)
        if answer is None:
            return None

        # Emoji are removed here too, so a stored entry is never read aloud with one.
        cleaned = speakable([answer.output.entry])
        if not cleaned:
            return None

        # The model and the length are logged, never the text: the entry is private.
        logger.info(
            "LLM diary entry from %s in %d ms, %d characters",
            answer.label,
            round(answer.elapsed_ms),
            len(cleaned[0]),
        )
        return cleaned[0]
