"""LLM adapter: invents the name of one new soldier with the cheap batch chain."""

from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.protocol.actions import MAX_SOLDIER_NAME_LENGTH
from machiavillager.infrastructure.llm_text_writer import TextWriter

NAME_TOOL_NAME: Final = "deliver_soldier_name"
NAME_TOOL_DESCRIPTION: Final = "Deliver the name he gives one new soldier of his army."


class SoldierNameOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    name: str = Field(
        description=f"The soldier's name, at most {MAX_SOLDIER_NAME_LENGTH} characters, no emoji."
    )


class LlmSoldierNamer(TextWriter[SoldierNameOutput]):
    """Names one soldier with the first model in the batch chain that answers in time."""

    log_name = "LLM soldier name"
    failure_outcome = "no name written"
    output_type = SoldierNameOutput
    tool_name = NAME_TOOL_NAME
    tool_description = NAME_TOOL_DESCRIPTION
    text_field = "name"

    async def write_name(self, messages: list[PromptMessage]) -> str | None:
        """Return the text. None when every model fails or none has a key."""

        return await self._write(messages)
