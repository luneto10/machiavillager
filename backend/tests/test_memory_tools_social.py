"""The social memory tools: hearsay, caught lies and promises, and their speaker-only refusals."""

import asyncio
import contextlib
from pathlib import Path

from pydantic_ai import Agent
from test_memory_tools import PLAYER, _calls_then_answers

from machiavillager.application.ports import Hearsay
from machiavillager.infrastructure.memory_tools import NOT_THE_SPEAKER, memory_toolset
from machiavillager.infrastructure.world_memory import (
    BAD_PROMISE_KIND,
    EMPTY,
    LIE_NOTED,
    NO_SUCH_GOAL,
    NOTED,
    PROMISE_MADE,
    open_world,
)


def _run(tool: str, args: dict, toolset) -> str:
    """Call one tool with these arguments and return what the tool answered."""

    agent = Agent(_calls_then_answers(tool, args), toolsets=[toolset])
    return asyncio.run(agent.run("hi")).output


def _counter(calls: list[int]):
    async def nudge() -> None:
        calls.append(1)

    return nudge


def test_remember_about_another_player_is_hearsay_sourced_to_the_speaker(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        toolset = memory_toolset(db, PLAYER, False, name="Ana")

        result = _run("remember", {"key": "stole", "text": "stole bread", "about": "Bob"}, toolset)

        assert result == NOTED
        assert db.hearsay("Bob") == [Hearsay("Ana", "stole bread")]


def test_a_lie_for_the_speaker_is_recorded_and_nudges_affinity_once(tmp_path: Path):
    calls: list[int] = []
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        toolset = memory_toolset(db, PLAYER, False, name="Ana", nudge=_counter(calls))

        result = _run(
            "call_out_lie",
            {"player": "Ana", "claim": "paid all", "fact": "paid 2 of 5"},
            toolset,
        )

        assert result == LIE_NOTED
        assert db.caught_lies(PLAYER) == 1
        assert calls == [1]


def test_a_lie_for_someone_else_is_refused_and_nothing_is_nudged(tmp_path: Path):
    calls: list[int] = []
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        toolset = memory_toolset(db, PLAYER, False, name="Ana", nudge=_counter(calls))

        result = _run(
            "call_out_lie",
            {"player": "Bob", "claim": "paid all", "fact": "paid 2 of 5"},
            toolset,
        )

        assert result == NOT_THE_SPEAKER
        assert db.caught_lies(PLAYER) == 0
        assert calls == []


def test_a_lie_with_an_empty_fact_is_refused_and_not_nudged(tmp_path: Path):
    calls: list[int] = []
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        toolset = memory_toolset(db, PLAYER, False, name="Ana", nudge=_counter(calls))

        result = _run("call_out_lie", {"player": "Ana", "claim": "paid", "fact": ""}, toolset)

        assert result == EMPTY
        assert calls == []


def test_a_lie_is_refused_when_the_speaker_name_is_unknown(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        toolset = memory_toolset(db, PLAYER, False)

        result = _run(
            "call_out_lie",
            {"player": "Ana", "claim": "paid all", "fact": "paid 2 of 5"},
            toolset,
        )

        assert result == NOT_THE_SPEAKER


def test_a_promise_to_the_speaker_is_made_as_a_threat(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        toolset = memory_toolset(db, PLAYER, False, name="Ana")

        result = _run(
            "make_promise",
            {"player": "Ana", "kind": "threat", "text": "I warned you."},
            toolset,
        )

        assert result == PROMISE_MADE
        assert db.active_promises(PLAYER)[0].kind == "threat"


def test_a_promise_to_someone_else_is_refused(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        toolset = memory_toolset(db, PLAYER, False, name="Ana")

        result = _run(
            "make_promise",
            {"player": "Bob", "kind": "promise", "text": "a reward"},
            toolset,
        )

        assert result == NOT_THE_SPEAKER
        assert db.active_promises(PLAYER) == []


def test_a_promise_with_a_bad_kind_or_another_players_request_is_refused(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        bob_goal = db.set_goal("get bread", "Bob", "minecraft:bread", 5).goal_id
        toolset = memory_toolset(db, PLAYER, False, name="Ana")

        bad_kind = _run("make_promise", {"player": "Ana", "kind": "bribe", "text": "gold"}, toolset)
        bob_request = _run(
            "make_promise",
            {"player": "Ana", "kind": "threat", "text": "later", "goal_id": bob_goal},
            toolset,
        )

        assert bad_kind == BAD_PROMISE_KIND
        assert bob_request == NO_SUCH_GOAL
