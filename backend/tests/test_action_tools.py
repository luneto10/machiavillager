import asyncio

from pydantic_ai import Agent
from pydantic_ai.messages import ModelMessage, ModelResponse, TextPart, ToolCallPart, ToolReturnPart
from pydantic_ai.models.function import AgentInfo, FunctionModel

from machiavillager.application.ports import GameActions
from machiavillager.infrastructure.action_tools import INVALID_SOUND, action_toolset


def _calls_then_answers(tool: str, args: dict) -> FunctionModel:
    """A fake model that calls one tool, then answers with what the tool returned."""

    def respond(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        returned = [part for m in messages for part in m.parts if isinstance(part, ToolReturnPart)]
        if not returned:
            return ModelResponse(parts=[ToolCallPart(tool_name=tool, args=args)])
        return ModelResponse(parts=[TextPart(content=str(returned[-1].content))])

    return FunctionModel(respond)


def _advertised_tools(actions: GameActions) -> list[str]:
    """The tool names the model would see for these actions."""

    seen: list[str] = []

    def respond(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        seen.extend(tool.name for tool in info.function_tools)
        return ModelResponse(parts=[TextPart(content="ok")])

    agent = Agent(FunctionModel(respond), toolsets=[action_toolset(actions)])
    asyncio.run(agent.run("hi"))
    return seen


class _Recorder:
    """Stands in for the handler's run: records each call and answers with one result."""

    def __init__(self, result: str = "done") -> None:
        self.result = result
        self.calls: list[tuple[str, str | None]] = []

    async def run(self, kind: str, sound: str | None) -> str:
        self.calls.append((kind, sound))
        return self.result


def test_only_offered_actions_become_tools_with_their_names():
    actions = GameActions(offered=("stop_following", "play_sound"), run=_Recorder().run)

    assert _advertised_tools(actions) == ["stop_following", "play_sound"]


def test_each_action_has_its_tool_name():
    actions = GameActions(offered=("follow", "stop_following", "play_sound"), run=_Recorder().run)

    assert _advertised_tools(actions) == ["follow_me", "stop_following", "play_sound"]


def test_follow_me_runs_follow_and_returns_the_result():
    recorder = _Recorder("done")
    actions = GameActions(offered=("follow",), run=recorder.run)
    agent = Agent(_calls_then_answers("follow_me", {}), toolsets=[action_toolset(actions)])

    result = asyncio.run(agent.run("vem aqui"))

    assert recorder.calls == [("follow", None)]
    assert result.output == "done"


def test_play_sound_runs_with_the_name_and_returns_the_result():
    recorder = _Recorder("refused: he is not in the mood")
    actions = GameActions(offered=("play_sound",), run=recorder.run)
    agent = Agent(
        _calls_then_answers("play_sound", {"name": "bell"}), toolsets=[action_toolset(actions)]
    )

    result = asyncio.run(agent.run("toca o sino"))

    assert recorder.calls == [("play_sound", "bell")]
    assert result.output == "refused: he is not in the mood"


def test_a_sound_outside_the_allowlist_returns_a_result_and_runs_nothing():
    recorder = _Recorder()
    actions = GameActions(offered=("play_sound",), run=recorder.run)
    agent = Agent(
        _calls_then_answers("play_sound", {"name": "explosion"}),
        toolsets=[action_toolset(actions)],
    )

    result = asyncio.run(agent.run("toca uma explosao"))

    assert recorder.calls == []
    assert result.output == INVALID_SOUND
