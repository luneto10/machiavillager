"""LLM adapter: classifies one answer to a meeting's closing question and writes the reply line."""

import logging
import time
from typing import Final

from pydantic import BaseModel, Field
from pydantic_ai import Agent, ToolOutput
from pydantic_ai.exceptions import ModelAPIError, UnexpectedModelBehavior
from pydantic_ai.models import Model

from machiavillager.application.ports import MeetingReplyRequest, MeetingReplyResult
from machiavillager.domain.protocol.common import ReplyAnswer
from machiavillager.infrastructure.llm_writer import MODEL_RETRIES, Pair, build_chain
from machiavillager.infrastructure.model_params import settings_for_label
from machiavillager.infrastructure.settings import Settings

logger = logging.getLogger(__name__)

REPLY_TOOL_NAME: Final = "deliver_meeting_reply"
REPLY_TOOL_DESCRIPTION: Final = "Deliver the classified answer and the one line he says in reply."


class MeetingReplyOutput(BaseModel):
    # No docstring on purpose: PydanticAI appends it to the tool description the model sees.

    answer: ReplyAnswer = Field(
        description=(
            "How the player answered: agree for a clear yes, refuse for a clear no or hostile, "
            "unsure for a question, a joke, off topic or ambiguous."
        ),
    )
    line: str = Field(
        description=(
            "His one spoken reply, in character, which also ends the meeting. No braces, no emoji."
        ),
    )


# A model's agent, built once, with the label it answers under.
ReplyRoute = tuple[str, Agent[None, MeetingReplyOutput]]


class LlmMeetingReplyWriter:
    """Classifies one answer with the first model in the main chain that answers in time."""

    def __init__(self, pairs: list[Pair], *, timeout_seconds: float, max_tokens: int) -> None:
        # Built once here, so a reply only pays for its own request.
        self._routes: list[ReplyRoute] = [(label, _build_agent(model)) for label, model in pairs]

        # Kept so each route builds its own settings, as in chat: the cap depends on the model.
        self._timeout_seconds = timeout_seconds
        self._max_tokens = max_tokens

    @property
    def has_models(self) -> bool:
        """True when at least one main-chain model has a key, so a reply can be written at all."""

        return bool(self._routes)

    @classmethod
    def from_settings(cls, settings: Settings) -> "LlmMeetingReplyWriter":
        """Build the main chain from settings. Pairs whose provider has no key are skipped."""

        # Only the keys are logged, once, for the pairs that were left out.
        skipped: set[str] = set()
        pairs = build_chain(settings, settings.llm_chain, skipped, [])
        if skipped:
            logger.info("LLM meeting reply pairs skipped, no key: %s", ", ".join(sorted(skipped)))
        return cls(
            pairs,
            timeout_seconds=settings.llm_timeout_seconds,
            max_tokens=settings.llm_max_tokens,
        )

    async def write_reply(self, request: MeetingReplyRequest) -> MeetingReplyResult | None:
        """Return the answer and the line. None when every model fails or none has a key."""

        try:
            return await self._answer(request)
        except Exception as error:
            # Type name only: the error text can hold provider details.
            logger.warning("LLM meeting reply failed, nothing sent: %s", type(error).__name__)
            return None

    async def _answer(self, request: MeetingReplyRequest) -> MeetingReplyResult | None:
        """Try the models in order and return the first reply that answers."""

        # Without a model there is nothing to ask; from_settings already logged the skipped pairs.
        if not self._routes:
            return None

        # The rules and facts are the system messages; the player's answer is the last user message.
        instructions = "\n\n".join(
            message.content for message in request.messages if message.role == "system"
        )
        prompt = request.messages[-1].content

        # Timed from the first attempt, so the latency is the whole wait for the reply.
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
                    "LLM meeting reply %s failed (%s, status=%s), trying the next",
                    label,
                    type(error).__name__,
                    status,
                )
                continue

            elapsed_ms = (time.perf_counter() - started) * 1000
            # Only the answer is logged, never the line: the use case checks the line again.
            logger.info(
                "LLM meeting reply from %s in %d ms, answer=%s",
                label,
                round(elapsed_ms),
                result.output.answer,
            )
            return MeetingReplyResult(answer=result.output.answer, line=result.output.line)

        logger.warning("LLM meeting reply: every model failed, nothing sent")
        return None


def _build_agent(model: Model) -> Agent[None, MeetingReplyOutput]:
    """An agent whose only output is the deliver_meeting_reply tool."""

    # The tool is the only output, so a plain-text answer is rejected and falls through.
    return Agent(
        model,
        output_type=ToolOutput(
            MeetingReplyOutput,
            name=REPLY_TOOL_NAME,
            description=REPLY_TOOL_DESCRIPTION,
        ),
        retries=MODEL_RETRIES,
    )
