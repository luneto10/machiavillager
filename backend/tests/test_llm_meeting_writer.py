import asyncio
import logging

from pydantic_ai.exceptions import ModelHTTPError
from pydantic_ai.messages import ModelMessage, ModelResponse, ToolCallPart
from pydantic_ai.models.function import AgentInfo, FunctionModel

from machiavillager.application.ports import MeetingRequest
from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.infrastructure.llm_meeting_writer import LlmMeetingWriter
from machiavillager.infrastructure.llm_writer import Pair
from machiavillager.infrastructure.settings import Settings

REQUEST = MeetingRequest(
    messages=[
        PromptMessage("system", "Rules."),
        PromptMessage("user", "Write the meeting."),
    ]
)


def _answers(*lines: str) -> FunctionModel:
    """A fake model that always calls deliver_meeting with these lines."""

    def reply(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        return ModelResponse(
            parts=[ToolCallPart(tool_name="deliver_meeting", args={"lines": list(lines)})],
            model_name="fake-ok",
        )

    return FunctionModel(reply, model_name="fake-ok")


def _fails_with_429() -> FunctionModel:
    """A fake model whose provider answers HTTP 429, like a rate limit."""

    def reply(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        raise ModelHTTPError(status_code=429, model_name="fake-429", body={"error": "rate"})

    return FunctionModel(reply, model_name="fake-429")


def _writer(*pairs: Pair) -> LlmMeetingWriter:
    return LlmMeetingWriter(list(pairs), timeout_seconds=4.0, max_tokens=800)


def _write(writer: LlmMeetingWriter) -> list[str]:
    return asyncio.run(writer.write_meeting(REQUEST))


def test_a_good_answer_returns_its_lines_with_emoji_removed():
    writer = _writer(("groq:fake-ok", _answers("Sit down. \U0001f600", "All right.")))

    assert _write(writer) == ["Sit down.", "All right."]


def test_a_failing_first_model_falls_through_to_the_second(caplog):
    writer = _writer(
        ("groq:fake-429", _fails_with_429()),
        ("groq:fake-ok", _answers("second", "talk")),
    )

    with caplog.at_level(logging.INFO):
        lines = _write(writer)

    assert lines == ["second", "talk"]
    assert "LLM meeting groq:fake-429 failed (ModelHTTPError, status=429)" in caplog.text
    assert "LLM meeting from groq:fake-ok in" in caplog.text


def test_every_model_failing_returns_nothing_and_logs_once(caplog):
    writer = _writer(("groq:fake-429", _fails_with_429()))

    with caplog.at_level(logging.WARNING):
        lines = _write(writer)

    assert lines == []
    assert caplog.text.count("LLM meeting: every model failed") == 1


def test_no_keys_at_all_means_no_meeting_model():
    writer = LlmMeetingWriter.from_settings(Settings(_env_file=None))

    assert not writer.has_models
    assert _write(writer) == []
