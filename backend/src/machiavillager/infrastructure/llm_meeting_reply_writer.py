"""LLM adapter: classifies one answer to a meeting's closing question and writes the reply line."""

import logging
from typing import Final

from pydantic import BaseModel, Field

from machiavillager.application.ports import MeetingReplyRequest, MeetingReplyResult
from machiavillager.domain.protocol.common import ReplyAnswer
from machiavillager.infrastructure.llm_chain import ChainWriter, Pair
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
        description="His one spoken reply, in character. No braces, no emoji.",
    )
    end: bool = Field(
        default=False,
        description=(
            "True only in an open talk when he is done with it, so the line is his farewell. "
            "False keeps the talk going."
        ),
    )


class LlmMeetingReplyWriter(ChainWriter[MeetingReplyOutput]):
    """Classifies one answer with the first model in the main chain that answers in time."""

    log_name = "LLM meeting reply"
    failure_outcome = "nothing sent"

    def __init__(self, pairs: list[Pair], *, timeout_seconds: float, max_tokens: int) -> None:
        super().__init__(
            pairs,
            MeetingReplyOutput,
            REPLY_TOOL_NAME,
            REPLY_TOOL_DESCRIPTION,
            timeout_seconds=timeout_seconds,
            max_tokens=max_tokens,
        )

    @classmethod
    def from_settings(cls, settings: Settings) -> "LlmMeetingReplyWriter":
        """Build the main chain from settings. Pairs whose provider has no key are skipped."""

        return cls(
            cls.pairs_from_settings(settings, settings.llm_chain),
            timeout_seconds=settings.meeting_reply_timeout_seconds,
            max_tokens=settings.llm_max_tokens,
        )

    async def write_reply(self, request: MeetingReplyRequest) -> MeetingReplyResult | None:
        """Return the answer and the line. None when every model fails or none has a key."""

        return await self._guarded(self._answer(request), fallback=None)

    async def _answer(self, request: MeetingReplyRequest) -> MeetingReplyResult | None:
        """Try the models in order and return the first reply that answers."""

        # Without a model there is nothing to ask; from_settings already logged the skipped pairs.
        if not self._routes:
            return None

        answer = await self._ask(request.messages)
        if answer is None:
            return None

        # Only the answer is logged, never the line: the use case checks the line again.
        logger.info(
            "LLM meeting reply from %s in %d ms, answer=%s",
            answer.label,
            round(answer.elapsed_ms),
            answer.output.answer,
        )
        return MeetingReplyResult(
            answer=answer.output.answer, line=answer.output.line, end=answer.output.end
        )
