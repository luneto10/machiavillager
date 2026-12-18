"""The shared body of the writers that ask the batch chain for one piece of text."""

import logging
from typing import ClassVar, Self

from pydantic import BaseModel

from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.text_clean import speakable
from machiavillager.infrastructure.llm_chain import ChainWriter, Pair
from machiavillager.infrastructure.settings import Settings

logger = logging.getLogger(__name__)


class TextWriter[Out: BaseModel](ChainWriter[Out]):
    """Asks the first batch model that answers for one text field and returns it cleaned.

    A subclass names its tool, its output model and which field of it holds the text, and adds a
    method named for what it writes that calls {@link _write}.
    """

    output_type: ClassVar[type[BaseModel]]
    tool_name: ClassVar[str]
    tool_description: ClassVar[str]
    # The field of the output model that holds the text.
    text_field: ClassVar[str]

    def __init__(self, pairs: list[Pair], *, timeout_seconds: float, max_tokens: int) -> None:
        super().__init__(
            pairs,
            self.output_type,
            self.tool_name,
            self.tool_description,
            timeout_seconds=timeout_seconds,
            max_tokens=max_tokens,
        )

    @classmethod
    def from_settings(cls, settings: Settings) -> Self:
        """Build the batch chain from settings. Pairs whose provider has no key are skipped."""

        # Every text writer is a batch job, so it shares the batch chain and its limits.
        return cls(
            cls.pairs_from_settings(settings, settings.llm_chain_batch),
            timeout_seconds=settings.llm_batch_timeout_seconds,
            max_tokens=settings.llm_batch_max_tokens,
        )

    async def _write(self, messages: list[PromptMessage]) -> str | None:
        """The text. None when every model fails or none has a key."""

        return await self._guarded(self._answer(messages), fallback=None)

    async def _answer(self, messages: list[PromptMessage]) -> str | None:
        # Without a model there is nothing to ask; from_settings already logged the skipped pairs.
        if not self._routes:
            return None

        answer = await self._ask(messages)
        if answer is None:
            return None

        # Emoji are removed here too, so a stored text is never read aloud with one.
        cleaned = speakable([getattr(answer.output, self.text_field)])
        if not cleaned:
            return None

        # The model and the length are logged, never the text: it is private.
        logger.info(
            "%s from %s in %d ms, %d characters",
            self.log_name,
            answer.label,
            round(answer.elapsed_ms),
            len(cleaned[0]),
        )
        return cleaned[0]
