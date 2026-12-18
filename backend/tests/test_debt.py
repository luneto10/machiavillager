"""Requests he makes for items: the goal table, the payments and deadline the mod reports, the
track_debt action that set_goal sends, the due day in the prompt, the debtor situation and the
meeting topic that charges a request."""

import asyncio
import contextlib
import json
import sqlite3
from datetime import UTC, datetime
from pathlib import Path
from uuid import UUID

import pytest
from fakes import FakeBridge, FakeClock
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError
from pydantic_ai import Agent
from test_memory_tools import PLAYER, _calls_then_answers

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.handle_game_event import HandleGameEvent
from machiavillager.application.handle_lines_needed import fits_kind
from machiavillager.application.handle_player_chat import HandlePlayerChat, _goal_text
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
from machiavillager.infrastructure.memory_tools import memory_toolset, refusal_text
from machiavillager.infrastructure.world_memory import (
    BAD_AMOUNT,
    BAD_ITEM,
    DEBT_NEEDS_PLAYER,
    GOAL_SET,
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


def _make_request(db: WorldDatabase, amount: int = 10) -> int:
    made = db.set_goal("get bread for the bakery", "Pulin", "minecraft:bread", amount)
    assert made.goal_id is not None
    return made.goal_id


# A world database from before requests existed: six migrations, one goal row.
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
        assert version == len(MIGRATIONS)


def test_a_request_needs_the_players_name(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        assert db.set_goal("get bread", None, "minecraft:bread", 5) == GoalSet(
            DEBT_NEEDS_PLAYER, None
        )
        assert db.active_goals() == []


def test_a_request_is_listed_with_its_item_and_amount(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        goal_id = _make_request(db, amount=10)

        assert db.active_goals() == [
            Goal(goal_id, "get bread for the bakery", "Pulin", item="minecraft:bread", amount=10)
        ]


def test_a_partial_payment_keeps_the_request_open(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        goal_id = _make_request(db, amount=10)

        assert db.pay_debt(goal_id, 4, "active") == 4

        goal = db.active_goals()[0]
        assert (goal.amount, goal.paid) == (10, 4)


def test_paying_the_rest_completes_the_request(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        goal_id = _make_request(db, amount=10)
        db.pay_debt(goal_id, 4, "active")

        assert db.pay_debt(goal_id, 6, "completed") == 10
        assert db.active_goals() == []


def test_a_request_that_runs_out_is_failed(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        goal_id = _make_request(db, amount=10)

        db.pay_debt(goal_id, 0, "failed")

        assert db.active_goals() == []


@pytest.mark.parametrize(
    "item", ["minecraft:bread", "minecraft:iron_ingot", "minecraft:diamond_sword"]
)
def test_every_allowed_item_matches_the_contract(item: str):
    message = _example("action_track_debt.json")
    message["args"]["item"] = item

    assert _parse(message).args.item == item


@pytest.mark.parametrize(
    ("field", "value"),
    [("item", "sand"), ("amount", 0), ("amount", 65), ("days", 0), ("days", 8)],
)
def test_a_track_debt_outside_the_contract_is_rejected(field: str, value):
    message = _example("action_track_debt.json")
    message["args"][field] = value

    with pytest.raises(ValidationError):
        _parse(message)


def test_a_track_debt_action_matches_the_contract():
    action = _parse(_example("action_track_debt.json"))

    assert isinstance(action, TrackDebtAction)
    assert (action.args.item, action.args.amount, action.args.days) == ("minecraft:bread", 10, 2)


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


def test_a_paid_debt_without_its_item_is_rejected():
    message = _example("game_event_paid_debt.json")
    del message["data"]["item"]

    with pytest.raises(ValidationError):
        _parse(message)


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
        data=GameEventData(player_uuid=UUID(PLAYER), player_name="Pulin", kind=kind, **fields),
    )


class FakeMemories:
    """Records each payment the handler settles; the total paid is what the goal holds so far."""

    def __init__(self, total: int = 0) -> None:
        self.payments: list[tuple[int | None, int | None, str]] = []
        self._total = total

    def pay_debt(self, goal_id: int, amount: int, status: str, remaining: int | None = None) -> int:
        self.payments.append((goal_id, amount, status))
        return self._total

    def keep_promises(self, goal_id: int) -> list:
        return []

    def last_day(self) -> int | None:
        return None


def _handle(event: GameEventEvent, memories: FakeMemories | None = None) -> ConversationStore:
    store = ConversationStore()
    asyncio.run(HandleGameEvent(store, FakeClock(), memories=memories)(event))
    return store


def _text(store: ConversationStore) -> str:
    return store.recent(KEY, now=1000.0)[0].text


def test_a_partial_delivery_is_remembered_with_what_is_still_owed():
    memories = FakeMemories()

    store = _handle(
        _game_event("paid_debt", item="minecraft:bread", goal_id=3, amount=4, remaining=6), memories
    )

    assert store.recent(KEY, now=1000.0) == [
        ConversationLine(
            "Pulin", "Pulin gave you 4 bread; 6 still owed.", from_npc=False, system=True
        )
    ]
    assert memories.payments == [(3, 4, "active")]


def test_the_last_delivery_names_the_whole_request_and_completes_it():
    memories = FakeMemories(total=10)

    store = _handle(
        _game_event("paid_debt", item="minecraft:bread", goal_id=3, amount=6, remaining=0), memories
    )

    assert _text(store) == "Pulin delivered all 10 bread."
    assert memories.payments == [(3, 6, "completed")]


def test_an_overdue_request_is_remembered_and_fails_the_goal():
    memories = FakeMemories()

    store = _handle(
        _game_event("debt_overdue", item="minecraft:bread", goal_id=3, remaining=6), memories
    )

    assert _text(store) == "Pulin let the deadline pass: 6 bread never delivered."
    assert memories.payments == [(3, 0, "failed")]


def test_the_goal_line_names_who_owes_what_and_how_long_is_left():
    goal = Goal(
        3, "get bread for the bakery", "Pulin", item="minecraft:bread", amount=10, paid=4, due_day=6
    )

    assert _goal_text(goal, today=4) == (
        "get bread for the bakery (Pulin owes 6 of 10 bread, due in 2 days)"
    )
    assert _goal_text(goal, today=5) == (
        "get bread for the bakery (Pulin owes 6 of 10 bread, due in 1 day)"
    )
    assert _goal_text(goal, today=6) == (
        "get bread for the bakery (Pulin owes 6 of 10 bread, due today)"
    )
    assert _goal_text(goal, today=None) == "get bread for the bakery (Pulin owes 6 of 10 bread)"


def test_a_request_the_game_tracks_is_stamped_with_its_due_day(tmp_path: Path):
    bridge = FakeBridge()
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        goal_id = _make_request(db, amount=10)
        handler = HandlePlayerChat(
            object(),
            bridge,
            ConversationStore(),
            lambda: "",
            lambda: "mild",
            lambda: "act_01HZX8K2M9",
            FakeClock(),
            memories=db,
        )

        tracked = asyncio.run(handler._debt_tracker(4)(goal_id, "Pulin", "minecraft:bread", 10, 2))

        assert tracked is None
        assert bridge.actions[0].args.days == 2
        assert db.active_goals()[0].due_day == 6


def test_set_goal_asks_the_game_to_track_the_request(tmp_path: Path):
    sent: list[tuple] = []

    async def track(goal_id: int, name: str, item: str, amount: int, days: int) -> str | None:
        sent.append((goal_id, name, item, amount, days))
        return None

    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        agent = Agent(
            _calls_then_answers(
                "set_goal",
                {
                    "text": "get bread",
                    "player": "Pulin",
                    "item": "minecraft:bread",
                    "amount": 10,
                    "days": 2,
                },
            ),
            toolsets=[memory_toolset(db, PLAYER, False, track)],
        )

        output = asyncio.run(agent.run("bread please")).output

        assert output == f"{GOAL_SET}: id 1"
        assert sent == [(1, "Pulin", "minecraft:bread", 10, 2)]


def test_a_request_the_game_refuses_is_dropped_and_the_model_is_told(tmp_path: Path):
    async def refuse(goal_id: int, name: str, item: str, amount: int, days: int) -> str | None:
        return "item_not_in_phase"

    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        agent = Agent(
            _calls_then_answers(
                "set_goal",
                {"text": "get bread", "player": "Nobody", "item": "minecraft:bread", "amount": 3},
            ),
            toolsets=[memory_toolset(db, PLAYER, False, refuse)],
        )

        assert asyncio.run(agent.run("hi")).output == refusal_text("item_not_in_phase")
        assert db.active_goals() == []


def test_a_request_outside_the_allowlist_or_the_bounds_is_refused(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        assert db.set_goal("get sand", "Pulin", "sand", 1).result == BAD_ITEM
        assert db.set_goal("get bread", "Pulin", "minecraft:bread", 65).result == BAD_AMOUNT
        assert db.active_goals() == []


def test_a_debtor_line_is_fitted_only_with_the_player_named():
    assert fits_kind("mutter", "{player}, what you owe me is still in your pocket.", "debtor_near")
    assert not fits_kind("mutter", "What you owe me is still in someone's pocket.", "debtor_near")
    assert not fits_kind("mutter", "{player}, what you owe me is here.", None)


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


def test_the_debt_meeting_topic_is_charged_with_the_remaining_amount_and_item():
    event = _parse(_example("event_meeting_needed_debt.json"))
    assert isinstance(event, MeetingNeededEvent)

    prompt = build_meeting_prompt("persona", event.data, language="en", profanity="off")
    text = "\n".join(message.content for message in prompt)

    assert "Debt: 6 still owed to him, in bread (10 in all, 4 paid so far)" in text
    assert TOPIC_MEANINGS["debt"] in text


@pytest.mark.parametrize(
    "change",
    [
        lambda data: data.pop("debt"),
        lambda data: data.update(topics=["opening", "status", "closing"]),
        lambda data: data.update(debt={"item": "minecraft:bread", "owed": 4, "paid": 4}),
    ],
)
def test_a_debt_meeting_must_match_its_topic_and_owe_something(change):
    message = _example("event_meeting_needed_debt.json")
    change(message["data"])

    with pytest.raises(ValidationError):
        _parse(message)
