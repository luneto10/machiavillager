"""LLM adapter: writes the rolling summary of older talk with the cheap batch chain."""

from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.infrastructure.llm_text_writer import TextWriter

SUMMARY_TOOL_NAME: Final = "deliver_summary"
SUMMARY_TOOL_DESCRIPTION: Final = "Deliver your private summary of your past with a player."


class SummaryOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    summary: str = Field(
        description=(
            "Your private summary of everything older with this player, in third person about "
            "them and first person about you, at most 600 characters."
        )
    )


class LlmSummaryWriter(TextWriter[SummaryOutput]):
    """Writes one rolling summary with the first model in the batch chain that answers in time."""

    log_name = "LLM summary"
    failure_outcome = "no summary written"
    output_type = SummaryOutput
    tool_name = SUMMARY_TOOL_NAME
    tool_description = SUMMARY_TOOL_DESCRIPTION
    text_field = "summary"

    async def write_summary(self, messages: list[PromptMessage]) -> str | None:
        """Return the text. None when every model fails or none has a key."""

        return await self._write(messages)
