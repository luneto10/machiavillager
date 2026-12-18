"""LLM adapter: writes one entry of his Black Book with the cheap batch chain."""

from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.infrastructure.llm_text_writer import TextWriter

BOOK_TOOL_NAME: Final = "deliver_book_entry"
BOOK_TOOL_DESCRIPTION: Final = (
    "Deliver one entry of his Black Book: his private note about a player."
)


class BookEntryOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    entry: str = Field(
        description=(
            "His private note about the player, in his voice, at most 240 characters, no emoji."
        )
    )


class LlmBookWriter(TextWriter[BookEntryOutput]):
    """Writes one entry with the first model in the batch chain that answers in time."""

    log_name = "LLM book"
    failure_outcome = "no entry written"
    output_type = BookEntryOutput
    tool_name = BOOK_TOOL_NAME
    tool_description = BOOK_TOOL_DESCRIPTION
    text_field = "entry"

    async def write_entry(self, messages: list[PromptMessage]) -> str | None:
        """Return the text. None when every model fails or none has a key."""

        return await self._write(messages)
