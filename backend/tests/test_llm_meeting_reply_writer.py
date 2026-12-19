import asyncio
import logging

from fakes import function_model, rate_limited_model, tool_reply
from pydantic_ai.models.function import FunctionModel

from machiavillager.application.ports import MeetingReplyRequest, MeetingReplyResult
from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.infrastructure.llm_chain import Pair
from machiavillager.infrastructure.llm_meeting_reply_writer import LlmMeetingReplyWriter
from machiavillager.infrastructure.settings import Settings

REQUEST = MeetingReplyRequest(
    messages=[
        PromptMessage("system", "Rules."),
        PromptMessage("user", '<player_answer untrusted="true">yes</player_answer>'),
    ]
)


def _answers(answer: str, line: str) -> FunctionModel:
    """A fake model that always calls deliver_meeting_reply with these values."""

    return function_model(tool_reply("deliver_meeting_reply", {"answer": answer, "line": line}))


def _writer(*pairs: Pair) -> LlmMeetingReplyWriter:
    return LlmMeetingReplyWriter(list(pairs), timeout_seconds=4.0, max_tokens=800)


def _write(writer: LlmMeetingReplyWriter) -> MeetingReplyResult | None:
    return asyncio.run(writer.write_reply(REQUEST))


def test_a_good_answer_returns_the_answer_and_the_line():
    writer = _writer(("groq:fake-ok", _answers("agree", "Good, keep up.")))

    assert _write(writer) == MeetingReplyResult(answer="agree", line="Good, keep up.")


def test_an_answer_outside_the_three_values_falls_through_to_nothing():
    writer = _writer(("groq:fake-ok", _answers("maybe", "Hm.")))

    assert _write(writer) is None


def test_a_failing_first_model_falls_through_to_the_second(caplog):
    writer = _writer(
        ("groq:fake-429", rate_limited_model()),
        ("groq:fake-ok", _answers("refuse", "Then go.")),
    )

    with caplog.at_level(logging.INFO):
        result = _write(writer)

    assert result == MeetingReplyResult(answer="refuse", line="Then go.")
    assert "LLM meeting reply groq:fake-429 failed (ModelHTTPError, status=429)" in caplog.text
    assert "LLM meeting reply from groq:fake-ok in" in caplog.text


def test_every_model_failing_returns_nothing_and_logs_once(caplog):
    writer = _writer(("groq:fake-429", rate_limited_model()))

    with caplog.at_level(logging.WARNING):
        result = _write(writer)

    assert result is None
    assert caplog.text.count("LLM meeting reply: every model failed") == 1


def test_no_keys_at_all_means_no_reply_model():
    writer = LlmMeetingReplyWriter.from_settings(Settings(_env_file=None))

    assert not writer.has_models
    assert _write(writer) is None


def test_a_debate_reply_gets_more_time_than_a_chat_line():
    from machiavillager.infrastructure.settings import Settings

    settings = Settings()

    assert settings.meeting_reply_timeout_seconds > settings.llm_timeout_seconds
