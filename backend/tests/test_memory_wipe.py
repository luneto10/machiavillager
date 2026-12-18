import asyncio
import contextlib
import json
from pathlib import Path

import pytest
from fakes import make_services
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.api.bridge.events import handle_event
from machiavillager.application.black_book import pending_texts
from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.domain.protocol import (
    DeliverBlackBookAction,
    MemoryWipedEvent,
    parse_message,
)
from machiavillager.infrastructure.world_memory import MIGRATIONS, WorldDatabase

PLAYER = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"
KEY = f"player:{PLAYER}"


def _example(name: str) -> dict:
    return json.loads((VALID_DIR / name).read_text(encoding="utf-8"))


def _fill(db: WorldDatabase) -> None:
    # Every table the wipe must empty gets a row first, so an empty result means it was wiped.
    db.append(KEY, ConversationLine("Luciano", "hi", from_npc=False))
    db.remember(PLAYER, "name", "Lu")
    db.save_book_entry(PLAYER, "Luciano", "Gave me a pie.")
    db.save_diary_entry(4, "Day four. Bread.")
    db.save_summary(KEY, "He likes pie.", 1)
    db.set_goal("Get the iron.", PLAYER, "minecraft:iron_ingot", 10)


def test_wipe_empties_chat_notes_summaries_goals_and_book(tmp_path: Path):
    with contextlib.closing(WorldDatabase(tmp_path / "world.sqlite")) as db:
        _fill(db)

        db.wipe()

        assert db.load(KEY, 20) == []
        assert db.list(PLAYER) == []
        assert db.book_entries() == []
        assert db.diary_entries() == []
        assert db.summary(KEY) is None
        assert db.active_goals() == []


def test_wipe_keeps_the_schema_and_the_version(tmp_path: Path):
    path = tmp_path / "world.sqlite"
    with contextlib.closing(WorldDatabase(path)) as db:
        _fill(db)
        db.wipe()

    with contextlib.closing(WorldDatabase(path)) as reopened:
        version = reopened._connection.execute("PRAGMA user_version").fetchone()[0]
        tables = {
            row[0]
            for row in reopened._connection.execute(
                "SELECT name FROM sqlite_master WHERE type = 'table'"
            )
        }

    assert version == len(MIGRATIONS)
    assert {"messages", "memories", "summaries", "goals", "book"} <= tables


def test_the_world_can_be_written_again_after_a_wipe(tmp_path: Path):
    with contextlib.closing(WorldDatabase(tmp_path / "world.sqlite")) as db:
        _fill(db)
        db.wipe()

        db.save_book_entry(PLAYER, "Luciano", "Fresh start.")

        assert db.book_entries() == [("Luciano", "Fresh start.")]


def test_a_wipe_of_an_empty_world_changes_nothing(tmp_path: Path):
    with contextlib.closing(WorldDatabase(tmp_path / "world.sqlite")) as db:
        db.wipe()

        assert db.book_entries() == []


def test_the_memory_wiped_example_parses_as_memory_wiped():
    message = parse_message(json.dumps(_example("event_memory_wiped.json")))

    assert isinstance(message, MemoryWipedEvent)
    assert message.data.model_dump() == {}


def test_memory_wiped_calls_the_wipe_and_sends_nothing_back():
    calls: list[str] = []
    services = make_services(on_memory_wiped=lambda: calls.append("wiped"))
    event = parse_message(json.dumps(_example("event_memory_wiped.json")))

    asyncio.run(handle_event(event, services))

    assert calls == ["wiped"]
    assert services.game_bridge.actions == []


def test_memory_wiped_rejects_extra_data():
    message = _example("event_memory_wiped.json")
    message["data"] = {"everything": True}

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_the_pending_example_parses_with_its_goals():
    message = parse_message(json.dumps(_example("action_deliver_black_book_pending.json")))

    assert isinstance(message, DeliverBlackBookAction)
    assert message.args.pending == [
        "Get Pulin to hand over the iron.",
        "Keep Ana close until the vote.",
    ]


def test_a_book_without_pending_has_none():
    message = _example("action_deliver_black_book.json")

    assert parse_message(json.dumps(message)).args.pending == []


def test_six_pending_goals_are_rejected():
    message = _example("action_deliver_black_book_pending.json")
    message["args"]["pending"] = ["goal"] * 6

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_a_pending_goal_of_201_characters_is_rejected():
    message = _example("action_deliver_black_book_pending.json")
    message["args"]["pending"] = ["x" * 201]

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_an_empty_pending_goal_is_rejected():
    message = _example("action_deliver_black_book_pending.json")
    message["args"]["pending"] = [""]

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_pending_texts_keeps_the_first_five_non_empty_ones_cut_to_200():
    texts = ["", "a" * 300, "b", "c", "d", "e", "f"]

    result = pending_texts(texts)

    assert [len(text) for text in result] == [200, 1, 1, 1, 1]


def test_forgetting_the_conversations_leaves_nothing_to_read():
    store = ConversationStore()
    store.add(KEY, ConversationLine("Luciano", "hi", from_npc=False), now=0.0)

    store.forget_all()

    assert store.recent(KEY, now=1.0) == []
