"""LLM adapter: writes one entry of his Emperor's Diary with the cheap batch chain."""

from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.protocol.actions import MAX_DIARY_ENTRY_LENGTH
from machiavillager.infrastructure.llm_text_writer import TextWriter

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
        )
    )


class LlmDiaryWriter(TextWriter[DiaryEntryOutput]):
    """Writes one diary entry with the first model in the batch chain that answers in time."""

    log_name = "LLM diary"
    failure_outcome = "no entry written"
    output_type = DiaryEntryOutput
    tool_name = DIARY_TOOL_NAME
    tool_description = DIARY_TOOL_DESCRIPTION
    text_field = "entry"

    async def write_entry(self, messages: list[PromptMessage]) -> str | None:
        """Return the text. None when every model fails or none has a key."""

        return await self._write(messages)
