"""LLM adapter: writes one edition of the Gazette of the Empire with the cheap batch chain."""

from typing import Final, Self

from pydantic import BaseModel, Field

from machiavillager.application.ports import GazetteDraft
from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.text_clean import speakable
from machiavillager.infrastructure.llm_chain import ChainWriter, Pair
from machiavillager.infrastructure.settings import Settings

GAZETTE_TOOL_NAME: Final = "deliver_gazette_edition"
GAZETTE_TOOL_DESCRIPTION: Final = "Deliver one edition of the Gazette of the Empire."


class GazetteOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    front: str = Field(description="The front page, at most 300 characters, no emoji.")
    palace: str = Field(description="Seen from the palace, at most 300 characters, no emoji.")
    wanted: str = Field(default="", description="Wanted and debts, or empty when there are none.")
    source: str = Field(
        default="", description="The anonymous source, or empty when nothing was overheard."
    )


class LlmGazetteWriter(ChainWriter[GazetteOutput]):
    """Writes an edition with one call to the first batch model that answers in time."""

    log_name = "LLM gazette"
    failure_outcome = "no edition written"

    def __init__(self, pairs: list[Pair], *, timeout_seconds: float, max_tokens: int) -> None:
        super().__init__(
            pairs,
            GazetteOutput,
            GAZETTE_TOOL_NAME,
            GAZETTE_TOOL_DESCRIPTION,
            timeout_seconds=timeout_seconds,
            max_tokens=max_tokens,
        )

    @classmethod
    def from_settings(cls, settings: Settings) -> Self:
        """Build the batch chain from settings. Pairs whose provider has no key are skipped."""

        return cls(
            cls.pairs_from_settings(settings, settings.llm_chain_batch),
            timeout_seconds=settings.llm_batch_timeout_seconds,
            max_tokens=settings.llm_batch_max_tokens,
        )

    async def write_edition(self, messages: list[PromptMessage]) -> GazetteDraft | None:
        """Return the sections' text. None when every model fails or none has a key."""

        return await self._guarded(self._answer(messages), fallback=None)

    async def _answer(self, messages: list[PromptMessage]) -> GazetteDraft | None:
        if not self._routes:
            return None

        answer = await self._ask(messages)
        if answer is None:
            return None

        # Emoji are removed here too; a section left empty by that stays empty.
        output = answer.output
        front, palace, wanted, source = (
            " ".join(speakable([text]))
            for text in (output.front, output.palace, output.wanted, output.source)
        )
        return GazetteDraft(front, palace, wanted, source)
