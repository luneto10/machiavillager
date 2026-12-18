import asyncio
import contextlib
from pathlib import Path

import pytest
from pydantic_ai import Agent
from pydantic_ai.messages import ModelMessage, ModelResponse, TextPart, ToolCallPart, ToolReturnPart
from pydantic_ai.models.function import AgentInfo, FunctionModel

from machiavillager.infrastructure.memory_tools import memory_toolset, refusal_text
from machiavillager.infrastructure.world_memory import (
    DEBT_NEEDS_PLAYER,
    GOAL_SET,
    NOTED,
    open_world,
)

PLAYER = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"


def _calls_then_answers(tool: str, args: dict) -> FunctionModel:
    """A fake model that calls one tool, then answers with what the tool returned."""

    def respond(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        returned = [part for m in messages for part in m.parts if isinstance(part, ToolReturnPart)]
        if not returned:
            return ModelResponse(parts=[ToolCallPart(tool_name=tool, args=args)])
        return ModelResponse(parts=[TextPart(content=str(returned[-1].content))])

    return FunctionModel(respond)


def _advertised_tools(has_memories: bool, store) -> list[str]:
    """The tool names the model would see for this player."""

    seen: list[str] = []

    def respond(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        seen.extend(tool.name for tool in info.function_tools)
        return ModelResponse(parts=[TextPart(content="ok")])

    toolset = memory_toolset(store, PLAYER, has_memories)
    agent = Agent(FunctionModel(respond), toolsets=[toolset])
    asyncio.run(agent.run("hi"))
    return seen


def _accepting(sent: list[tuple]):
    """A game that takes every request, and keeps what it was asked to track."""

    async def track(goal_id: int, name: str, item: str, amount: int, days: int) -> str | None:
        sent.append((goal_id, name, item, amount, days))
        return None

    return track


def test_only_remember_and_set_goal_are_offered_with_no_notes(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        assert _advertised_tools(False, db) == [
            "remember",
            "set_goal",
            "call_out_lie",
            "make_promise",
        ]


def test_forget_is_offered_once_there_is_a_note_to_forget(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        assert _advertised_tools(True, db) == [
            "remember",
            "set_goal",
            "call_out_lie",
            "make_promise",
            "forget",
        ]


def test_update_goal_is_not_offered_at_all(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        db.set_goal("get bread", PLAYER, "minecraft:bread", 4)
        assert "update_goal" not in _advertised_tools(True, db)


def test_remember_saves_the_note_and_returns_the_store_result(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        agent = Agent(
            _calls_then_answers("remember", {"key": "name", "text": "Lu"}),
            toolsets=[memory_toolset(db, PLAYER, False)],
        )

        result = asyncio.run(agent.run("me chama de Lu"))

        assert result.output == NOTED
        assert [(memory.key, memory.text) for memory in db.list(PLAYER)] == [("name", "Lu")]


def test_forget_deletes_the_note_and_returns_the_store_result(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        db.remember(PLAYER, "name", "Lu")
        agent = Agent(
            _calls_then_answers("forget", {"key": "name"}),
            toolsets=[memory_toolset(db, PLAYER, True)],
        )

        result = asyncio.run(agent.run("esquece meu nome"))

        assert result.output == "forgotten"
        assert db.list(PLAYER) == []


def test_set_goal_makes_the_request_and_the_game_tracks_it(tmp_path: Path):
    sent: list[tuple] = []
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        agent = Agent(
            _calls_then_answers(
                "set_goal",
                {
                    "text": "get bread for the bakery",
                    "player": PLAYER,
                    "item": "minecraft:bread",
                    "amount": 10,
                },
            ),
            toolsets=[memory_toolset(db, PLAYER, False, _accepting(sent))],
        )

        result = asyncio.run(agent.run("bring me bread"))

        assert result.output == f"{GOAL_SET}: id 1"
        assert sent == [(1, PLAYER, "minecraft:bread", 10, 1)]
        assert [goal.item for goal in db.active_goals()] == ["minecraft:bread"]


@pytest.mark.parametrize(
    ("amount", "days", "expected_days"),
    [
        (10, None, 1),
        (11, None, 2),
        (64, None, 7),
        (25, 9, 7),
        (25, 0, 1),
        (25, 2, 2),
    ],
)
def test_days_default_to_one_per_ten_items_and_stay_between_one_and_seven(
    tmp_path: Path, amount: int, days: int | None, expected_days: int
):
    sent: list[tuple] = []
    args: dict = {"text": "get coal", "player": PLAYER, "item": "minecraft:coal", "amount": amount}
    if days is not None:
        args["days"] = days
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        agent = Agent(
            _calls_then_answers("set_goal", args),
            toolsets=[memory_toolset(db, PLAYER, False, _accepting(sent))],
        )

        asyncio.run(agent.run("coal please"))

        assert sent[0][4] == expected_days


def test_a_request_the_game_does_not_track_is_dropped_and_said_so(tmp_path: Path):
    async def refuse(goal_id: int, name: str, item: str, amount: int, days: int) -> str | None:
        return "item_not_in_phase"

    with contextlib.closing(open_world(tmp_path, "w")) as db:
        agent = Agent(
            _calls_then_answers(
                "set_goal",
                {"text": "get bread", "player": PLAYER, "item": "minecraft:bread", "amount": 4},
            ),
            toolsets=[memory_toolset(db, PLAYER, False, refuse)],
        )

        result = asyncio.run(agent.run("bread"))

        assert result.output == refusal_text("item_not_in_phase")
        assert db.active_goals() == []


def test_a_request_without_a_player_is_refused_and_nothing_is_tracked(tmp_path: Path):
    sent: list[tuple] = []
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        agent = Agent(
            _calls_then_answers(
                "set_goal", {"text": "get bread", "item": "minecraft:bread", "amount": 4}
            ),
            toolsets=[memory_toolset(db, PLAYER, False, _accepting(sent))],
        )

        result = asyncio.run(agent.run("bread"))

        assert result.output == DEBT_NEEDS_PLAYER
        assert sent == []
