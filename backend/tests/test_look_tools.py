import asyncio

from pydantic_ai import Agent
from pydantic_ai.messages import ModelMessage, ModelResponse, TextPart, ToolCallPart, ToolReturnPart
from pydantic_ai.models.function import AgentInfo, FunctionModel

from machiavillager.application.ports import WorldLook
from machiavillager.domain.perception import Need
from machiavillager.infrastructure.look_tools import NOTHING_FOUND, look_toolset


def _calls_then_answers(tool: str, args: dict) -> FunctionModel:
    """A fake model that calls one tool, then answers with what the tool returned."""

    def respond(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        returned = [part for m in messages for part in m.parts if isinstance(part, ToolReturnPart)]
        if not returned:
            return ModelResponse(parts=[ToolCallPart(tool_name=tool, args=args)])
        return ModelResponse(parts=[TextPart(content=str(returned[-1].content))])

    return FunctionModel(respond)


def _advertised_tools(look: WorldLook) -> list[str]:
    """The tool names the model would see for this look."""

    seen: list[str] = []

    def respond(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        seen.extend(tool.name for tool in info.function_tools)
        return ModelResponse(parts=[TextPart(content="ok")])

    agent = Agent(FunctionModel(respond), toolsets=[look_toolset(look)])
    asyncio.run(agent.run("hi"))
    return seen


def _look(offered: tuple, facts: list[str], asked: list[Need] | None = None) -> WorldLook:
    async def fetch(need: Need) -> list[str]:
        if asked is not None:
            asked.append(need)
        return facts

    return WorldLook(offered=offered, fetch=fetch)


def test_only_offered_kinds_become_tools_with_their_names():
    look = _look(("ore", "world"), [])

    assert _advertised_tools(look) == ["ore", "world_state"]


def test_each_kind_has_its_tool_name():
    look = _look(("village", "structure", "ore", "recipe", "nearby", "player", "world"), [])

    assert _advertised_tools(look) == [
        "village",
        "structure",
        "ore",
        "recipe",
        "nearby",
        "my_state",
        "world_state",
    ]


def test_ore_tool_fetches_the_need_and_returns_its_facts():
    asked: list[Need] = []
    look = _look(("ore",), ["nearest diamond at {place1}, about 40 blocks"], asked)
    agent = Agent(_calls_then_answers("ore", {"name": "diamond"}), toolsets=[look_toolset(look)])

    result = asyncio.run(agent.run("onde tem diamante?"))

    assert asked == [Need("ore", "diamond")]
    assert result.output == "nearest diamond at {place1}, about 40 blocks"


def test_an_empty_fetch_gives_the_nothing_found_text():
    look = _look(("world",), [])
    agent = Agent(_calls_then_answers("world_state", {}), toolsets=[look_toolset(look)])

    result = asyncio.run(agent.run("que tempo esta?"))

    assert result.output == NOTHING_FOUND


def test_an_unknown_ore_name_is_refused_without_a_fetch():
    asked: list[Need] = []
    look = _look(("ore",), ["should not appear"], asked)
    agent = Agent(
        _calls_then_answers("ore", {"name": "unobtainium"}), toolsets=[look_toolset(look)]
    )

    result = asyncio.run(agent.run("onde tem unobtainium?"))

    assert asked == []
    assert result.output == NOTHING_FOUND


def test_a_fetch_that_raises_reads_as_nothing_found():
    async def broken(need: Need) -> list[str]:
        raise RuntimeError("bridge broke")

    look = WorldLook(offered=("village",), fetch=broken)
    agent = Agent(_calls_then_answers("village", {}), toolsets=[look_toolset(look)])

    result = asyncio.run(agent.run("cade a aldeia?"))

    assert result.output == NOTHING_FOUND
