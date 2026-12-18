"""Hearsay, caught lies and promises in the world file; old files upgraded to hold them."""

import contextlib
import sqlite3
from pathlib import Path

from test_memory_tools import PLAYER

from machiavillager.application.ports import Hearsay, Memory, Promise
from machiavillager.infrastructure.world_memory import (
    ABOUT_SELF,
    BAD_PROMISE_KIND,
    EMPTY,
    LIE_NOTED,
    MIGRATIONS,
    NO_SUCH_GOAL,
    NO_SUCH_NOTE,
    NOTED,
    PROMISE_MADE,
    RESERVED_KEY,
    TOO_LONG,
    WorldDatabase,
    open_world,
)


def test_hearsay_is_kept_with_its_speaker_and_listed_under_its_subject(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        assert db.remember(PLAYER, "stole", "stole bread", about="Bob", source="Ana") == NOTED

        assert db.hearsay("bob") == [Hearsay("Ana", "stole bread")]
        assert db.list(PLAYER) == []


def test_hearsay_is_newest_first_and_bounded_to_five(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        for number in range(7):
            db.remember(PLAYER, f"k{number}", f"claim {number}", about="Bob", source="Ana")

        heard = db.hearsay("Bob")

        assert len(heard) == 5
        assert heard[0] == Hearsay("Ana", "claim 6")


def test_hearsay_does_not_replace_the_speakers_own_note_with_the_same_key(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        db.remember(PLAYER, "likes", "bread")
        db.remember(PLAYER, "likes", "stole", about="Bob", source="Ana")

        assert db.list(PLAYER) == [Memory("likes", "bread", claimed=True)]
        assert db.hearsay("Bob") == [Hearsay("Ana", "stole")]


def test_a_note_about_the_speaker_is_refused_as_hearsay(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        result = db.remember(PLAYER, "me", "a thief", about="ana", source="Ana")

        assert result == ABOUT_SELF
        assert db.hearsay("ana") == []


def test_a_model_note_may_not_use_the_lie_prefix(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        assert db.remember(PLAYER, "lie_1", "never happened") == RESERVED_KEY
        assert db.forget(PLAYER, "lie_1") == NO_SUCH_NOTE
        assert db.caught_lies(PLAYER) == 0


def test_a_caught_lie_is_a_system_note_and_the_count_grows(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        assert db.call_out_lie(PLAYER, "I paid all", "paid 2 of 5") == LIE_NOTED
        assert db.call_out_lie(PLAYER, "I paid all", "paid 3 of 5") == LIE_NOTED

        assert db.caught_lies(PLAYER) == 2
        assert db.list(PLAYER) == [
            Memory("lie_1", "caught lying: I paid all vs paid 2 of 5", claimed=False),
            Memory("lie_2", "caught lying: I paid all vs paid 3 of 5", claimed=False),
        ]


def test_a_caught_lie_takes_a_number_after_the_newest_even_when_an_old_one_was_dropped(
    tmp_path: Path,
):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        db.call_out_lie(PLAYER, "a", "b")
        db.call_out_lie(PLAYER, "c", "d")
        # Fill the notes past the cap so the oldest lie is the one dropped.
        for number in range(19):
            db.remember(PLAYER, f"note{number}", "text")

        db.call_out_lie(PLAYER, "e", "f")

        keys = [note.key for note in db.list(PLAYER)]
        assert "lie_1" not in keys
        assert "lie_2" not in keys
        assert "lie_3" in keys


def test_an_empty_or_overlong_lie_is_refused_and_nothing_is_counted(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        assert db.call_out_lie(PLAYER, "  ", "paid 2 of 5") == EMPTY
        assert db.call_out_lie(PLAYER, "x" * 150, "y" * 150) == TOO_LONG
        assert db.caught_lies(PLAYER) == 0


def test_promises_are_listed_and_past_five_the_oldest_lapses(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        for number in range(6):
            assert db.make_promise(PLAYER, "Ana", "promise", f"reward {number}", None) == (
                PROMISE_MADE
            )

        texts = [promise.text for promise in db.active_promises(PLAYER)]

        assert texts == [f"reward {number}" for number in range(1, 6)]


def test_a_promise_needs_a_known_kind_text_and_an_open_request_of_that_player(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        bob_goal = db.set_goal("get bread", "Bob", "minecraft:bread", 5).goal_id

        assert db.make_promise(PLAYER, "Ana", "bribe", "gold", None) == BAD_PROMISE_KIND
        assert db.make_promise(PLAYER, "Ana", "promise", "   ", None) == EMPTY
        assert db.make_promise(PLAYER, "Ana", "promise", "later", 99) == NO_SUCH_GOAL
        assert db.make_promise(PLAYER, "Ana", "threat", "later", bob_goal) == NO_SUCH_GOAL
        assert db.active_promises(PLAYER) == []


def test_closing_a_request_keeps_the_promises_tied_to_it_only(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        goal_id = db.set_goal("get bread", "Ana", "minecraft:bread", 5).goal_id
        db.make_promise(PLAYER, "Ana", "promise", "I will reward you.", goal_id)
        db.make_promise(PLAYER, "Ana", "threat", "I will tell the village.", None)

        kept = db.keep_promises(goal_id)

        assert kept == [Promise(1, "promise", "I will reward you.", goal_id)]
        assert [promise.text for promise in db.active_promises(PLAYER)] == [
            "I will tell the village."
        ]


def test_a_wipe_empties_the_promises(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        db.make_promise(PLAYER, "Ana", "threat", "I warned you.", None)

        db.wipe()

        assert db.active_promises(PLAYER) == []


def test_a_version_seven_file_keeps_its_notes_and_gains_hearsay_and_promises(tmp_path: Path):
    path = tmp_path / "old.sqlite"
    with contextlib.closing(sqlite3.connect(path)) as connection:
        connection.executescript("".join(MIGRATIONS[:7]) + "PRAGMA user_version = 7;")
        connection.execute(
            "INSERT INTO memories (player, key, text, claimed) VALUES (?, 'likes', 'bread', 1)",
            (PLAYER,),
        )
        connection.commit()

    with contextlib.closing(WorldDatabase(path)) as upgraded:
        assert upgraded.list(PLAYER) == [Memory("likes", "bread", claimed=True)]
        assert upgraded.remember(PLAYER, "rumor", "stole", about="Bob", source="Ana") == NOTED
        assert upgraded.make_promise(PLAYER, "Ana", "promise", "a reward", None) == PROMISE_MADE
        version = upgraded._connection.execute("PRAGMA user_version").fetchone()[0]
    assert version == len(MIGRATIONS)


def test_a_version_eight_file_gains_the_promises_table(tmp_path: Path):
    path = tmp_path / "old.sqlite"
    with contextlib.closing(sqlite3.connect(path)) as connection:
        connection.executescript("".join(MIGRATIONS[:8]) + "PRAGMA user_version = 8;")
        connection.commit()

    with contextlib.closing(WorldDatabase(path)) as upgraded:
        assert upgraded.make_promise(PLAYER, "Ana", "threat", "I warned you.", None) == (
            PROMISE_MADE
        )
        assert upgraded.hearsay("Ana") == []
