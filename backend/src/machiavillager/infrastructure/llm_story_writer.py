"""LLM adapter: writes the secret story of one world with the cheap batch chain."""

from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.application.story_seed_prompt import MAX_SEED_LENGTH
from machiavillager.infrastructure.llm_text_writer import TextWriter

STORY_TOOL_NAME: Final = "deliver_story_seed"
STORY_TOOL_DESCRIPTION: Final = "Deliver the secret story of this world's Machiavillager."


class StorySeedOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    story: str = Field(
        description=(
            f"One labeled line per ingredient, at most {MAX_SEED_LENGTH} characters in total, "
            "no emoji."
        )
    )


class LlmStoryWriter(TextWriter[StorySeedOutput]):
    """Writes one story with the first model in the batch chain that answers in time."""

    log_name = "LLM story seed"
    failure_outcome = "no story written"
    output_type = StorySeedOutput
    tool_name = STORY_TOOL_NAME
    tool_description = STORY_TOOL_DESCRIPTION
    text_field = "story"

    async def write_seed(self, messages: list[PromptMessage]) -> str | None:
        """Return the text. None when every model fails or none has a key."""

        return await self._write(messages)
