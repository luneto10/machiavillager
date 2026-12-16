"""LLM adapter: writes the whole talk of one meeting in one call, through the main chat chain."""

import logging
from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.ports import MeetingRequest
from machiavillager.domain.text_clean import speakable
from machiavillager.infrastructure.llm_chain import ChainWriter, Pair
from machiavillager.infrastructure.settings import Settings

logger = logging.getLogger(__name__)

MEETING_TOOL_NAME: Final = "deliver_meeting"
MEETING_TOOL_DESCRIPTION: Final = "Deliver the lines of one meeting, one per topic, in order."


class MeetingOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    lines: list[str] = Field(
        min_length=1,
        description=(
            "The talk: one item per topic, in the order the topics were given. Each item is one "
            "spoken sentence or two, with no braces."
        ),
    )


class LlmMeetingWriter(ChainWriter[MeetingOutput]):
    """Writes one meeting talk with the first model in the main chain that answers in time."""

    log_name = "LLM meeting"
    failure_outcome = "no lines written"

    def __init__(self, pairs: list[Pair], *, timeout_seconds: float, max_tokens: int) -> None:
        super().__init__(
            pairs,
            MeetingOutput,
            MEETING_TOOL_NAME,
            MEETING_TOOL_DESCRIPTION,
            timeout_seconds=timeout_seconds,
            max_tokens=max_tokens,
        )

    @classmethod
    def from_settings(cls, settings: Settings) -> "LlmMeetingWriter":
        """Build the main chain from settings. Pairs whose provider has no key are skipped."""

        return cls(
            cls.pairs_from_settings(settings, settings.llm_chain),
            timeout_seconds=settings.llm_timeout_seconds,
            max_tokens=settings.llm_max_tokens,
        )

    async def write_meeting(self, request: MeetingRequest) -> list[str]:
        """Return the raw lines of one talk. [] when every model fails or none has a key."""

        return await self._guarded(self._answer(request), fallback=[])

    async def _answer(self, request: MeetingRequest) -> list[str]:
        """Try the models in order and return the first talk that answers."""

        # Without a model there is nothing to ask; from_settings already logged the skipped pairs.
        if not self._routes:
            return []

        answer = await self._ask(request.messages)
        if answer is None:
            return []

        # Emoji are removed here too, so a stored line is never read aloud with one.
        lines = speakable(answer.output.lines)

        # The count is logged, never the text: the use case checks the talk again.
        logger.info(
            "LLM meeting from %s in %d ms, %d lines",
            answer.label,
            round(answer.elapsed_ms),
            len(lines),
        )
        return lines
