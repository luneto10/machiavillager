"""LLM adapter: writes one entry of his Black Book with the cheap batch chain."""

import logging
from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.text_clean import speakable
from machiavillager.infrastructure.llm_chain import ChainWriter, Pair
from machiavillager.infrastructure.settings import Settings

logger = logging.getLogger(__name__)

BOOK_TOOL_NAME: Final = "deliver_book_entry"
BOOK_TOOL_DESCRIPTION: Final = (
    "Deliver one entry of his Black Book: his private note about a player."
)


class BookEntryOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    entry: str = Field(
        description=(
            "His private note about the player, in his voice, at most 240 characters, no emoji."
        ),
    )


class LlmBookWriter(ChainWriter[BookEntryOutput]):
    """Writes one entry with the first model in the batch chain that answers in time."""

    log_name = "LLM book"
    failure_outcome = "no entry written"

    def __init__(self, pairs: list[Pair], *, timeout_seconds: float, max_tokens: int) -> None:
        super().__init__(
            pairs,
            BookEntryOutput,
            BOOK_TOOL_NAME,
            BOOK_TOOL_DESCRIPTION,
            timeout_seconds=timeout_seconds,
            max_tokens=max_tokens,
        )

    @classmethod
    def from_settings(cls, settings: Settings) -> "LlmBookWriter":
        """Build the batch chain from settings. Pairs whose provider has no key are skipped."""

        # The book is a batch job, so it shares the batch chain and its limits, not the chat chain.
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
            "LLM book entry from %s in %d ms, %d characters",
            answer.label,
            round(answer.elapsed_ms),
            len(cleaned[0]),
        )
        return cleaned[0]
