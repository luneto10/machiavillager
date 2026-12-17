import asyncio

from fakes import function_model
from pydantic_ai.messages import ModelMessage, ModelResponse, ToolCallPart, ToolReturnPart
from pydantic_ai.models.function import AgentInfo, FunctionModel

from machiavillager.application.ports import WorldLook
from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.perception import Need
from machiavillager.infrastructure.llm_chain import Pair
from machiavillager.infrastructure.llm_writer import CANNED_LINES, LlmLineWriter

REQUIRED_FEELING = {"language": "en", "feeling_reason": "none", "feeling_delta": 0}
FACT = "biome plains, daytime, clear"


def _speak(*lines: str) -> ModelResponse:
    args = {"lines": list(lines), **REQUIRED_FEELING}
    return ModelResponse(parts=[ToolCallPart(tool_name="speak", args=args)], model_name="fake-ok")


def _returned(messages: list[ModelMessage]) -> list[str]:
    """The contents of the tool returns the model has been sent so far."""

    return [
        str(part.content)
        for message in messages
        for part in message.parts
        if isinstance(part, ToolReturnPart)
    ]


def _looks_then_speaks(tool: str, seen: list[str]) -> FunctionModel:
    """A fake model that calls one tool first, records what came back, then speaks."""

    def respond(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        returned = _returned(messages)
        if not returned:
            return ModelResponse(parts=[ToolCallPart(tool_name=tool, args={})], model_name="fake")
        seen.extend(returned)
        return _speak("Fact seen.")

    return FunctionModel(respond, model_name="fake-ok")


def _always_calls(tool: str) -> FunctionModel:
    """A fake model that keeps calling the tool and never speaks."""

    def respond(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        return ModelResponse(parts=[ToolCallPart(tool_name=tool, args={})], model_name="fake-loop")

    return FunctionModel(respond, model_name="fake-loop")


def _prompt() -> list[PromptMessage]:
    return [
        PromptMessage("system", "Fixed rules."),
        PromptMessage("system", "State. You have look tools."),
        PromptMessage("user", '<player_line from="luneto10">me fala do clima</player_line>'),
    ]


def _look(fetched: list[Need]) -> WorldLook:
    async def fetch(need: Need) -> list[str]:
        fetched.append(need)
        return [FACT]

    return WorldLook(offered=("world",), fetch=fetch)


def _writer(*pairs: Pair) -> LlmLineWriter:
    return LlmLineWriter(list(pairs), [], timeout_seconds=4.0)


def test_the_fetched_fact_reaches_the_model_and_the_speak_comes_back():
    fetched: list[Need] = []
    seen: list[str] = []
    writer = _writer(("groq:fake-ok", _looks_then_speaks("world_state", seen)))

    reply = asyncio.run(writer.write_reply(_prompt(), irritated=False, look=_look(fetched)))

    assert fetched == [Need("world")]
    assert seen == [FACT]
    assert reply.lines == ["Fact seen."]


def test_a_model_that_keeps_calling_tools_falls_to_the_next_route():
    fetched: list[Need] = []
    looping = _always_calls("world_state")
    writer = _writer(
        ("groq:fake-loop", looping), ("groq:fake-ok", function_model(_speak("second")))
    )

    reply = asyncio.run(writer.write_reply(_prompt(), irritated=False, look=_look(fetched)))

    assert reply.lines == ["second"]
    assert reply.model == "groq:fake-ok"
    assert len(fetched) == 2


def test_a_model_that_only_loops_on_tools_ends_in_the_canned_line():
    writer = _writer(("groq:fake-loop", _always_calls("world_state")))

    reply = asyncio.run(writer.write_reply(_prompt(), irritated=False, look=_look([])))

    assert len(reply.lines) == 1
    assert reply.lines[0] in CANNED_LINES
