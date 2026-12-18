import asyncio
import logging

from fakes import function_model, rate_limited_model, tool_reply
from pydantic_ai.models.function import FunctionModel

from machiavillager.application.ports import MeetingRequest
from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.infrastructure.llm_chain import Pair
from machiavillager.infrastructure.llm_meeting_writer import LlmMeetingWriter
from machiavillager.infrastructure.settings import Settings

REQUEST = MeetingRequest(
    messages=[
        PromptMessage("system", "Rules."),
        PromptMessage("user", "Write the meeting."),
    ]
)


def _answers(*lines: str) -> FunctionModel:
    """A fake model that always calls deliver_meeting with these lines."""

    return function_model(tool_reply("deliver_meeting", {"lines": list(lines)}))


def _writer(*pairs: Pair) -> LlmMeetingWriter:
    return LlmMeetingWriter(list(pairs), timeout_seconds=4.0, max_tokens=800)


def _write(writer: LlmMeetingWriter) -> list[str]:
    return asyncio.run(writer.write_meeting(REQUEST))


def test_a_good_answer_returns_its_lines_with_emoji_removed():
    writer = _writer(("groq:fake-ok", _answers("Sit down. \U0001f600", "All right.")))

    assert _write(writer).lines == ["Sit down.", "All right."]


def test_a_failing_first_model_falls_through_to_the_second(caplog):
    writer = _writer(
        ("groq:fake-429", rate_limited_model()),
        ("groq:fake-ok", _answers("second", "talk")),
    )

    with caplog.at_level(logging.INFO):
        lines = _write(writer)

    assert lines.lines == ["second", "talk"]
    assert "LLM meeting groq:fake-429 failed (ModelHTTPError, status=429)" in caplog.text
    assert "LLM meeting from groq:fake-ok in" in caplog.text


def test_every_model_failing_returns_nothing_and_logs_once(caplog):
    writer = _writer(("groq:fake-429", rate_limited_model()))

    with caplog.at_level(logging.WARNING):
        lines = _write(writer)

    assert lines.lines == []
    assert caplog.text.count("LLM meeting: every model failed") == 1


def test_no_keys_at_all_means_no_meeting_model():
    writer = LlmMeetingWriter.from_settings(Settings(_env_file=None))

    assert not writer.has_models
    assert _write(writer).lines == []
