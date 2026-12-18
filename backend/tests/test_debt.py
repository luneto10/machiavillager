"""Debts he charges: the goal table, the payments and deadline the mod reports, the track_debt
action that set_goal sends, the debtor situation and the meeting topic that charges a debt."""

import asyncio
import contextlib
import json
import sqlite3
from datetime import UTC, datetime
from pathlib import Path
from uuid import UUID

import pytest
from fakes import FakeClock
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError
from pydantic_ai import Agent
from test_memory_tools import PLAYER, _calls_then_answers

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.handle_game_event import HandleGameEvent
from machiavillager.application.handle_lines_needed import fits_kind
from machiavillager.application.handle_player_chat import _goal_text
from machiavillager.application.line_batch_prompt import SITUATION_RULES, build_batch_prompt
from machiavillager.application.meeting_prompt import TOPIC_MEANINGS, build_meeting_prompt
from machiavillager.application.ports import Goal, GoalSet
from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    GameEventData,
    GameEventEvent,
    MeetingNeededEvent,
    TrackDebtAction,
    parse_message,
)
from machiavillager.infrastructure.memory_tools import DEBT_NOT_TRACKED, memory_toolset
from machiavillager.infrastructure.world_memory import (
    BAD_EMERALDS,
    DEBT_CLOSES,
    DEBT_NEEDS_PLAYER,
    GOAL_SET,
    GOAL_UPDATED,
    MIGRATIONS,
    WorldDatabase,
    open_world,
)

KEY = f"player:{PLAYER}"
EXAMPLES = Path(VALID_DIR)


def _example(name: str) -> dict:
    return json.loads((EXAMPLES / name).read_text(encoding="utf-8"))


def _parse(message: dict):
    return parse_message(json.dumps(message))


def _tracked_debt(db: WorldDatabase, goal_id: int | None = None) -> Goal:
    """The one active goal of the world, which is the debt the test just made."""

    goals = db.active_goals()
    assert len(goals) == 1
    return goals[0]


def _make_debt(db: WorldDatabase, owed: int = 12) -> int:
    made = db.set_goal("make Luciano pay back the emeralds", "Luciano", owed)
    assert made.goal_id is not None
    return made.goal_id


# A world database from before debts existed: six migrations, one goal row.
def test_a_version_six_file_is_upgraded_and_keeps_its_goals(tmp_path: Path):
    path = tmp_path / "old.sqlite"
    with contextlib.closing(sqlite3.connect(path)) as connection:
        connection.executescript("".join(MIGRATIONS[:6]) + "PRAGMA user_version = 6;")
        connection.execute(
            "INSERT INTO goals (id, text, status, player, updated_at)"
            " VALUES (1, 'get the bakery rebuilt', 'active', NULL, 0)"
        )
        connection.commit()

    with contextlib.closing(WorldDatabase(path)) as upgraded:
        assert upgraded.active_goals() == [Goal(1, "get the bakery rebuilt", None)]
        version = upgraded._connection.execute("PRAGMA user_version").fetchone()[0]
        assert version == 7


def test_a_debt_needs_the_players_name(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        assert db.set_goal("he owes me", None, 5) == GoalSet(DEBT_NEEDS_PLAYER, None)
        assert db.active_goals() == []


@pytest.mark.parametrize("emeralds", [0, 641])
def test_a_debt_outside_one_to_640_emeralds_is_refused(tmp_path: Path, emeralds: int):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        made = db.set_goal("he owes me", "Luciano", emeralds)

    assert made.goal_id is None
    assert made.result == BAD_EMERALDS


def test_a_debt_is_listed_with_what_he_is_owed_and_what_was_paid(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        goal_id = _make_debt(db, owed=12)

        assert _tracked_debt(db) == Goal(
            goal_id, "make Luciano pay back the emeralds", "Luciano", 12, 0
        )


def test_update_goal_cannot_close_a_debt(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        goal_id = _make_debt(db)

        assert db.update_goal(goal_id, "completed") == DEBT_CLOSES
        assert _tracked_debt(db).owed == 12


def test_update_goal_still_closes_a_plain_goal(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        made = db.set_goal("get the bakery rebuilt", None)

        assert db.update_goal(made.goal_id, "completed") == GOAL_UPDATED
        assert db.active_goals() == []


def test_a_partial_payment_keeps_the_debt_open(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        goal_id = _make_debt(db, owed=12)

        db.pay_debt(goal_id, 5, "active")

        goal = _tracked_debt(db)
        assert (goal.owed, goal.paid) == (12, 5)


def test_paying_the_rest_completes_the_debt(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        goal_id = _make_debt(db, owed=12)
        db.pay_debt(goal_id, 5, "active")

        db.pay_debt(goal_id, 7, "completed")

        assert db.active_goals() == []


def test_a_debt_that_runs_out_is_failed(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        goal_id = _make_debt(db, owed=12)

        db.pay_debt(goal_id, 0, "failed")

        assert db.active_goals() == []


def _set_goal_through_the_model(db: WorldDatabase, args: dict, track) -> str:
    """Runs set_goal as the model would and returns the text it reads back."""

    toolset = memory_toolset(db, PLAYER, False, False, track)
    agent = Agent(_calls_then_answers("set_goal", args), toolsets=[toolset])
    return asyncio.run(agent.run("hi")).output


def test_a_debt_the_game_tracks_is_kept(tmp_path: Path):
    sent: list[tuple[int, str, int]] = []

    async def track(goal_id: int, name: str, emeralds: int) -> bool:
        sent.append((goal_id, name, emeralds))
        return True

    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        text = _set_goal_through_the_model(
            db, {"text": "make Luciano pay back", "player": "Luciano", "emeralds": 12}, track
        )

        assert text == f"{GOAL_SET}: id 1"
        assert sent == [(1, "Luciano", 12)]
        assert _tracked_debt(db).owed == 12


def test_a_debt_the_game_refuses_is_dropped_and_the_model_is_told(tmp_path: Path):
    async def track(goal_id: int, name: str, emeralds: int) -> bool:
        return False

    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        text = _set_goal_through_the_model(
            db, {"text": "make Nobody pay back", "player": "Nobody", "emeralds": 12}, track
        )

        assert text == DEBT_NOT_TRACKED
        assert db.active_goals() == []


def test_the_goal_line_in_the_prompt_shows_owed_and_paid():
    debt = Goal(3, "make Luciano pay back", "Luciano", owed=12, paid=4)
    plain = Goal(4, "get the bakery rebuilt", None)

    assert _goal_text(debt) == "make Luciano pay back (owed 12, paid 4)"
    assert _goal_text(plain) == "get the bakery rebuilt"


def test_a_track_debt_action_matches_the_contract():
    action = _parse(_example("action_track_debt.json"))

    assert isinstance(action, TrackDebtAction)
    assert action.args.emeralds == 12


@pytest.mark.parametrize("emeralds", [0, 641])
def test_a_track_debt_outside_the_range_is_rejected(emeralds: int):
    message = _example("action_track_debt.json")
    message["args"]["emeralds"] = emeralds

    with pytest.raises(ValidationError):
        _parse(message)


def test_a_track_debt_without_a_name_is_rejected():
    message = _example("action_track_debt.json")
    message["args"]["player_name"] = ""

    with pytest.raises(ValidationError):
        _parse(message)


@pytest.mark.parametrize(
    "name",
    ["game_event_paid_debt.json", "game_event_paid_debt_off.json", "game_event_debt_overdue.json"],
)
def test_the_debt_game_events_match_the_contract(name: str):
    assert isinstance(_parse(_example(name)), GameEventEvent)


def test_a_paid_debt_without_its_amount_is_rejected():
    message = _example("game_event_paid_debt.json")
    del message["data"]["amount"]

    with pytest.raises(ValidationError):
        _parse(message)


def test_a_debt_overdue_with_nothing_left_is_rejected():
    message = _example("game_event_debt_overdue.json")
    message["data"]["remaining"] = 0

    with pytest.raises(ValidationError):
        _parse(message)


def test_debt_fields_on_a_hit_are_rejected():
    message = _example("game_event_hit.json")
    message["data"]["goal_id"] = 3

    with pytest.raises(ValidationError):
        _parse(message)


def _game_event(kind: str, **fields) -> GameEventEvent:
    return GameEventEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_test00000005",
        event="game_event",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=GameEventData(player_uuid=UUID(PLAYER), player_name="Luciano", kind=kind, **fields),
    )


class FakeMemories:
    """Records each debt payment the handler settles."""

    def __init__(self) -> None:
        self.payments: list[tuple[int | None, int | None, str]] = []

    def pay_debt(self, goal_id: int, amount: int, status: str) -> None:
        self.payments.append((goal_id, amount, status))


def _handle(event: GameEventEvent, memories: FakeMemories | None = None) -> ConversationStore:
    store = ConversationStore()
    asyncio.run(HandleGameEvent(store, FakeClock(), memories=memories)(event))
    return store


def test_a_partial_payment_is_remembered_with_what_is_still_owed():
    memories = FakeMemories()

    store = _handle(_game_event("paid_debt", goal_id=3, amount=5, remaining=7), memories)

    assert store.recent(KEY, now=1000.0) == [
        ConversationLine(
            "Luciano", "Luciano paid you 5 emeralds; 7 still owed.", from_npc=False, system=True
        )
    ]
    assert memories.payments == [(3, 5, "active")]


def test_paying_off_the_debt_completes_the_goal():
    memories = FakeMemories()

    store = _handle(_game_event("paid_debt", goal_id=3, amount=7, remaining=0), memories)

    assert store.recent(KEY, now=1000.0)[0].text == "Luciano paid off the whole debt (7 emeralds)."
    assert memories.payments == [(3, 7, "completed")]


def test_an_overdue_debt_is_remembered_and_fails_the_goal():
    memories = FakeMemories()

    store = _handle(_game_event("debt_overdue", goal_id=3, remaining=7), memories)

    assert store.recent(KEY, now=1000.0)[0].text == (
        "Luciano let the debt run out: 7 emeralds never paid."
    )
    assert memories.payments == [(3, 0, "failed")]


def test_a_debtor_line_is_fitted_only_with_the_player_named():
    assert fits_kind(
        "mutter", "{player}, the emeralds you owe me are still in your pocket.", "debtor_near"
    )
    assert not fits_kind(
        "mutter", "The emeralds owed to me are still in someone's pocket.", "debtor_near"
    )
    assert not fits_kind("mutter", "{player}, the emeralds you owe me are here.", None)


def test_the_debtor_situation_asks_for_the_debt_and_the_player_name():
    prompt = build_batch_prompt(
        "persona",
        "mutter",
        "seeds",
        "bored",
        language="en",
        profanity="off",
        count=2,
        situation="debtor_near",
    )
    text = "\n".join(message.content for message in prompt)

    assert SITUATION_RULES["debtor_near"] in text
    assert "The only brace allowed is {player}" in text


def test_the_debt_meeting_topic_is_charged_with_the_remaining_amount():
    event = _parse(_example("event_meeting_needed_debt.json"))
    assert isinstance(event, MeetingNeededEvent)

    prompt = build_meeting_prompt("persona", event.data, language="en", profanity="off")
    text = "\n".join(message.content for message in prompt)

    assert "Debt: 8 emeralds still owed to him (12 in all, 4 paid so far)" in text
    assert TOPIC_MEANINGS["debt"] in text


@pytest.mark.parametrize(
    "change",
    [
        lambda data: data.pop("debt"),
        lambda data: data.update(topics=["opening", "status", "closing"]),
        lambda data: data.update(debt={"owed": 4, "paid": 4}),
    ],
)
def test_a_debt_meeting_must_match_its_topic_and_owe_something(change):
    message = _example("event_meeting_needed_debt.json")
    change(message["data"])

    with pytest.raises(ValidationError):
        _parse(message)
