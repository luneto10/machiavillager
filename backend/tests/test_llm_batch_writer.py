import asyncio
import logging

from fakes import function_model, plain_text_model, rate_limited_model
from pydantic_ai.messages import ModelResponse, ToolCallPart
from pydantic_ai.models.function import FunctionModel

from machiavillager.application.game_settings import GameSettings
from machiavillager.application.line_batch_prompt import SITUATION_RULES
from machiavillager.domain.npc_state import BAND_NAMES
from machiavillager.infrastructure.llm_batch_writer import LlmBatchWriter
from machiavillager.infrastructure.llm_chain import Pair
from machiavillager.infrastructure.settings import Settings

PERSONA = "Persona."


def _batch(*lines: str) -> ModelResponse:
    """A model reply that calls the deliver_lines tool with these lines."""

    return ModelResponse(
        parts=[ToolCallPart(tool_name="deliver_lines", args={"lines": list(lines)})],
        model_name="fake-ok",
    )


def _answers(*lines: str) -> FunctionModel:
    """A fake model that always delivers these lines."""

    return function_model(_batch(*lines))


def _writer(*pairs: Pair, language=lambda: "en") -> LlmBatchWriter:
    return LlmBatchWriter(
        list(pairs),
        timeout_seconds=20.0,
        max_tokens=1500,
        language=language,
        profanity=lambda: "mild",
        batch_size=15,
        band_batch_size=8,
        read_persona=lambda: PERSONA,
    )


def _write(writer: LlmBatchWriter) -> list[str]:
    return asyncio.run(writer.write_batch("bark", "partner", "calm"))


def _band_response(args: dict[str, list[str]]) -> ModelResponse:
    """A model reply that calls the deliver_band_lines tool with these five buckets."""

    return ModelResponse(
        parts=[ToolCallPart(tool_name="deliver_band_lines", args=args)],
        model_name="fake-ok",
    )


def _write_bands(writer: LlmBatchWriter) -> dict[str, list[str]]:
    return asyncio.run(writer.write_band_batch("hurt", "seeds", "calm"))


def test_a_situation_reaches_the_prompt_the_model_sees():
    prompts: list[str] = []

    def answer(messages, info):
        prompts.append(repr(messages))
        return _batch("Gravel always falls on the one who digs.")

    writer = _writer(("groq:fake-ok", FunctionModel(answer)))
    asyncio.run(writer.write_batch("mutter", "partner", "calm", None, "rain"))

    assert SITUATION_RULES["rain"] in prompts[0]


def test_a_good_answer_returns_its_lines():
    writer = _writer(("groq:fake-ok", _answers("Hey, {player}.", "Come here.")))

    assert _write(writer) == ["Hey, {player}.", "Come here."]


def test_emoji_are_removed_from_batch_lines_and_emoji_only_lines_are_dropped():
    writer = _writer(("groq:fake-ok", _answers("Hey, {player}. 😊", "😊🎉", "Come here.")))

    assert _write(writer) == ["Hey, {player}.", "Come here."]


def test_an_em_dash_is_stored_as_a_comma():
    writer = _writer(("groq:fake-ok", _answers("Vai, {player} — só aparece pra quem acredita.")))

    assert _write(writer) == ["Vai, {player}, só aparece pra quem acredita."]


def test_a_failing_first_model_falls_through_to_the_second(caplog):
    writer = _writer(
        ("groq:fake-429", rate_limited_model()),
        ("groq:fake-ok", _answers("second")),
    )

    with caplog.at_level(logging.INFO):
        lines = _write(writer)

    assert lines == ["second"]
    assert "LLM batch groq:fake-429 failed (ModelHTTPError, status=429), trying the next" in (
        caplog.text
    )
    assert "LLM batch from groq:fake-ok in" in caplog.text
    assert "1 lines" in caplog.text


def test_a_model_without_a_tool_call_falls_through_to_the_second():
    writer = _writer(
        ("groq:fake-text", plain_text_model()),
        ("groq:fake-ok", _answers("second")),
    )

    assert _write(writer) == ["second"]


def test_every_model_failing_returns_nothing_and_logs_once(caplog):
    writer = _writer(
        ("groq:fake-429", rate_limited_model()),
        ("groq:fake-text", plain_text_model()),
    )

    with caplog.at_level(logging.WARNING):
        lines = _write(writer)

    assert lines == []
    assert caplog.text.count("LLM batch: every model failed") == 1


def test_one_band_call_returns_the_lines_of_all_five_bands():
    band_args = {band: [f"{band.capitalize()} says hello there."] for band in BAND_NAMES}
    writer = _writer(
        ("groq:fake-ok", function_model(_band_response(band_args))),
    )

    assert _write_bands(writer) == band_args


def test_a_malformed_band_answer_falls_back_to_five_empty_buckets():
    writer = _writer(("groq:fake-text", plain_text_model()))

    assert _write_bands(writer) == {band: [] for band in BAND_NAMES}


def test_a_band_answer_missing_a_bucket_falls_back_to_five_empty_buckets():
    # Each bucket is required, so a reply without one is refused and nothing is delivered.
    partial = {band: ["Hello there."] for band in BAND_NAMES if band != "adored"}
    writer = _writer(("groq:fake-ok", function_model(_band_response(partial))))

    assert _write_bands(writer) == {band: [] for band in BAND_NAMES}


def test_pair_without_a_key_is_skipped_by_from_settings(caplog):
    settings = Settings(groq_api_key="x", _env_file=None)

    with caplog.at_level(logging.INFO):
        writer = LlmBatchWriter.from_settings(settings, GameSettings("en", "mild"))

    names = [agent.model.model_name for _, agent in writer._routes]
    assert names == ["openai/gpt-oss-120b"]
    assert "LLM batch pairs skipped, no key: nvidia:nvidia/nemotron-3.5-bolt-e4b" in caplog.text


def test_no_keys_at_all_means_no_batch_model():
    writer = LlmBatchWriter.from_settings(Settings(_env_file=None), GameSettings("en", "mild"))

    assert not writer.has_models
    assert _write(writer) == []


def test_the_batch_language_is_read_for_each_batch():
    prompts: list[str] = []

    def answer(messages, info):
        prompts.append(repr(messages))
        return _batch("Gravel always falls on the one who digs.")

    current = {"tag": "en"}
    writer = _writer(("groq:fake-ok", FunctionModel(answer)), language=lambda: current["tag"])
    asyncio.run(writer.write_batch("mutter", "partner", "calm"))
    current["tag"] = "pt-BR"
    asyncio.run(writer.write_batch("mutter", "partner", "calm"))

    assert "language with tag en" in prompts[0]
    assert "language with tag pt-BR" in prompts[1]
