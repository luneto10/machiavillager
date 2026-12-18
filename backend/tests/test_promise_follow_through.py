"""A closed request resolves the promises tied to it, and the event line says so."""

import asyncio
import contextlib
from pathlib import Path

from fakes import FakeClock
from test_debt import _game_event
from test_memory_tools import PLAYER

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.handle_game_event import HandleGameEvent
from machiavillager.infrastructure.world_memory import PROMISE_MADE, open_world

KEY = f"player:{PLAYER}"


class _NoDay:
    """The store as the session gives it: the real one, plus the last game day (none seen yet)."""

    def __init__(self, db) -> None:
        self._db = db

    def __getattr__(self, name):
        return getattr(self._db, name)

    def last_day(self) -> int | None:
        return None


def _handle(db, event) -> str:
    store = ConversationStore()
    asyncio.run(HandleGameEvent(store, FakeClock(), memories=_NoDay(db))(event))
    return store.recent(KEY, now=1000.0)[0].text


def test_a_delivered_request_keeps_its_promise_and_the_event_line_says_so(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        goal_id = db.set_goal("get bread", "Pulin", "minecraft:bread", 5).goal_id
        db.make_promise(PLAYER, "Pulin", "promise", "I will reward you.", goal_id)

        text = _handle(
            db,
            _game_event(
                "paid_debt", item="minecraft:bread", goal_id=goal_id, amount=5, remaining=0
            ),
        )

        assert 'You promised them: "I will reward you.". Say you keep your word.' in text
        assert db.active_promises(PLAYER) == []


def test_an_overdue_request_resolves_its_threat_as_warned(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        goal_id = db.set_goal("get bread", "Pulin", "minecraft:bread", 5).goal_id
        assert db.make_promise(PLAYER, "Pulin", "threat", "I warned you.", goal_id) == (
            PROMISE_MADE
        )

        text = _handle(
            db, _game_event("debt_overdue", item="minecraft:bread", goal_id=goal_id, remaining=5)
        )

        assert 'You warned them: "I warned you.".' in text
        assert db.active_promises(PLAYER) == []


def test_a_part_payment_leaves_the_promise_open(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        goal_id = db.set_goal("get bread", "Pulin", "minecraft:bread", 5).goal_id
        db.make_promise(PLAYER, "Pulin", "promise", "I will reward you.", goal_id)

        text = _handle(
            db,
            _game_event(
                "paid_debt", item="minecraft:bread", goal_id=goal_id, amount=2, remaining=3
            ),
        )

        assert "promised" not in text
        assert [promise.text for promise in db.active_promises(PLAYER)] == ["I will reward you."]


def test_a_promise_tied_to_no_request_is_not_resolved_by_another_request(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        goal_id = db.set_goal("get bread", "Pulin", "minecraft:bread", 5).goal_id
        db.make_promise(PLAYER, "Pulin", "promise", "Nothing tied.", None)

        _handle(
            db,
            _game_event(
                "paid_debt", item="minecraft:bread", goal_id=goal_id, amount=5, remaining=0
            ),
        )

        assert [promise.text for promise in db.active_promises(PLAYER)] == ["Nothing tied."]
