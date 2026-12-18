import asyncio
import contextlib
from pathlib import Path

from pydantic_ai import Agent
from pydantic_ai.messages import ModelMessage, ModelResponse, TextPart, ToolCallPart, ToolReturnPart
from pydantic_ai.models.function import AgentInfo, FunctionModel

from machiavillager.infrastructure.memory_tools import memory_toolset
from machiavillager.infrastructure.world_memory import GOAL_SET, GOAL_UPDATED, NOTED, open_world

PLAYER = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"


def _calls_then_answers(tool: str, args: dict) -> FunctionModel:
    """A fake model that calls one tool, then answers with what the tool returned."""

    def respond(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        returned = [part for m in messages for part in m.parts if isinstance(part, ToolReturnPart)]
        if not returned:
            return ModelResponse(parts=[ToolCallPart(tool_name=tool, args=args)])
        return ModelResponse(parts=[TextPart(content=str(returned[-1].content))])

    return FunctionModel(respond)


def _advertised_tools(has_memories: bool, has_goals: bool, store) -> list[str]:
    """The tool names the model would see for this player."""

    seen: list[str] = []

    def respond(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        seen.extend(tool.name for tool in info.function_tools)
        return ModelResponse(parts=[TextPart(content="ok")])

    toolset = memory_toolset(store, PLAYER, has_memories, has_goals)
    agent = Agent(FunctionModel(respond), toolsets=[toolset])
    asyncio.run(agent.run("hi"))
    return seen


def test_only_remember_and_set_goal_are_offered_with_no_notes_or_goals(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        assert _advertised_tools(False, False, db) == ["remember", "set_goal"]


def test_forget_and_update_goal_are_offered_once_there_is_one_to_change(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        assert _advertised_tools(True, True, db) == [
            "remember",
            "set_goal",
            "forget",
            "update_goal",
        ]


def test_remember_saves_the_note_and_returns_the_store_result(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        agent = Agent(
            _calls_then_answers("remember", {"key": "name", "text": "Lu"}),
            toolsets=[memory_toolset(db, PLAYER, False, False)],
        )

        result = asyncio.run(agent.run("me chama de Lu"))

        assert result.output == NOTED
        assert [(memory.key, memory.text) for memory in db.list(PLAYER)] == [("name", "Lu")]


def test_forget_deletes_the_note_and_returns_the_store_result(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        db.remember(PLAYER, "name", "Lu")
        agent = Agent(
            _calls_then_answers("forget", {"key": "name"}),
            toolsets=[memory_toolset(db, PLAYER, True, False)],
        )

        result = asyncio.run(agent.run("esquece meu nome"))

        assert result.output == "forgotten"
        assert db.list(PLAYER) == []


def test_set_goal_creates_the_goal_and_returns_its_id(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        agent = Agent(
            _calls_then_answers(
                "set_goal", {"text": "make luneto10 pay back the emeralds", "player": PLAYER}
            ),
            toolsets=[memory_toolset(db, PLAYER, False, False)],
        )

        result = asyncio.run(agent.run("you owe me"))

        assert result.output == f"{GOAL_SET}: id 1"
        assert [goal.text for goal in db.active_goals()] == ["make luneto10 pay back the emeralds"]


def test_update_goal_ends_the_goal_and_returns_the_store_result(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        db.set_goal("get the bakery rebuilt", None)
        agent = Agent(
            _calls_then_answers("update_goal", {"goal_id": 1, "status": "completed"}),
            toolsets=[memory_toolset(db, PLAYER, False, True)],
        )

        result = asyncio.run(agent.run("the bakery is done"))

        assert result.output == GOAL_UPDATED
        assert db.active_goals() == []
