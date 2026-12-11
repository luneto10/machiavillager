"""LLM adapter: writes the whole talk of one meeting in one call, through the main chat chain."""

import logging
import time
from typing import Final

from pydantic import BaseModel, Field
from pydantic_ai import Agent, ToolOutput
from pydantic_ai.exceptions import ModelAPIError, UnexpectedModelBehavior
from pydantic_ai.models import Model

from machiavillager.application.ports import MeetingRequest
from machiavillager.domain.text_clean import speakable
from machiavillager.infrastructure.llm_writer import MODEL_RETRIES, Pair, build_chain
from machiavillager.infrastructure.model_params import settings_for_label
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


# A model's agent, built once, with the label it answers under.
MeetingRoute = tuple[str, Agent[None, MeetingOutput]]


class LlmMeetingWriter:
    """Writes one meeting talk with the first model in the main chain that answers in time."""

    def __init__(self, pairs: list[Pair], *, timeout_seconds: float, max_tokens: int) -> None:
        # Built once here, so a meeting only pays for its own request.
        self._routes: list[MeetingRoute] = [(label, _build_agent(model)) for label, model in pairs]

        # Kept so each route builds its own settings, as in chat: the cap depends on the model.
        self._timeout_seconds = timeout_seconds
        self._max_tokens = max_tokens

    @property
    def has_models(self) -> bool:
        """True when at least one main-chain model has a key, so a talk can be written at all."""

        return bool(self._routes)

    @classmethod
    def from_settings(cls, settings: Settings) -> "LlmMeetingWriter":
        """Build the main chain from settings. Pairs whose provider has no key are skipped."""

        # Only the keys are logged, once, for the pairs that were left out.
        skipped: set[str] = set()
        pairs = build_chain(settings, settings.llm_chain, skipped, [])
        if skipped:
            logger.info("LLM meeting pairs skipped, no key: %s", ", ".join(sorted(skipped)))
        return cls(
            pairs,
            timeout_seconds=settings.llm_timeout_seconds,
            max_tokens=settings.llm_max_tokens,
        )

    async def write_meeting(self, request: MeetingRequest) -> list[str]:
        """Return the raw lines of one talk. [] when every model fails or none has a key."""

        try:
            return await self._answer(request)
        except Exception as error:
            # Type name only: the error text can hold provider details.
            logger.warning("LLM meeting failed, no lines written: %s", type(error).__name__)
            return []

    async def _answer(self, request: MeetingRequest) -> list[str]:
        """Try the models in order and return the first talk that answers."""

        # Without a model there is nothing to ask; from_settings already logged the skipped pairs.
        if not self._routes:
            return []

        # The rules and facts are the system messages; the request is the last user message.
        instructions = "\n\n".join(
            message.content for message in request.messages if message.role == "system"
        )
        prompt = request.messages[-1].content

        # Timed from the first attempt, so the latency is the whole wait for the talk.
        started = time.perf_counter()
        for label, agent in self._routes:
            try:
                result = await agent.run(
                    prompt,
                    instructions=instructions,
                    model_settings=settings_for_label(
                        label,
                        max_tokens=self._max_tokens,
                        timeout_seconds=self._timeout_seconds,
                    ),
                )
            except (ModelAPIError, UnexpectedModelBehavior) as error:
                # Type name and HTTP status only: the error text can hold provider details.
                status = getattr(error, "status_code", None)
                logger.info(
                    "LLM meeting %s failed (%s, status=%s), trying the next",
                    label,
                    type(error).__name__,
                    status,
                )
                continue

            elapsed_ms = (time.perf_counter() - started) * 1000
            # Emoji are removed here too, so a stored line is never read aloud with one.
            lines = speakable(result.output.lines)

            # The count is logged, never the text: the use case checks the talk again.
            logger.info(
                "LLM meeting from %s in %d ms, %d lines", label, round(elapsed_ms), len(lines)
            )
            return lines

        logger.warning("LLM meeting: every model failed, no lines written")
        return []


def _build_agent(model: Model) -> Agent[None, MeetingOutput]:
    """An agent whose only output is the deliver_meeting tool."""

    # The tool is the only output, so a plain-text answer is rejected and falls through.
    return Agent(
        model,
        output_type=ToolOutput(
            MeetingOutput,
            name=MEETING_TOOL_NAME,
            description=MEETING_TOOL_DESCRIPTION,
        ),
        retries=MODEL_RETRIES,
    )
