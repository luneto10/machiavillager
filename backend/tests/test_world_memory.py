import contextlib
import sqlite3
from pathlib import Path

from machiavillager.application.ports import Goal, Memory
from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.infrastructure.world_memory import (
    BAD_STATUS,
    EMPTY,
    FORGOTTEN,
    GOAL_SET,
    GOAL_UPDATED,
    MAX_ACTIVE_GOALS,
    MAX_KEY_LENGTH,
    MAX_MEMORIES_PER_PLAYER,
    MAX_TEXT_LENGTH,
    MIGRATIONS,
    NO_SUCH_GOAL,
    NO_SUCH_NOTE,
    NOTED,
    TOO_LONG,
    TOO_MANY_GOALS,
    WorldDatabase,
    open_world,
)

KEY = "conv_01HZX8K2M9"


def _line(text: str, *, from_npc: bool = False) -> ConversationLine:
    return ConversationLine("Luciano", text, from_npc=from_npc)


def test_load_returns_the_lines_oldest_first(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        db.append(KEY, _line("one"))
        db.append(KEY, _line("two", from_npc=True))

        assert db.load(KEY, 10) == [_line("one"), _line("two", from_npc=True)]


def test_load_with_a_limit_keeps_the_newest_lines(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        for number in range(5):
            db.append(KEY, _line(f"line {number}"))

        assert [line.text for line in db.load(KEY, 2)] == ["line 3", "line 4"]


def test_lines_survive_closing_and_reopening(tmp_path: Path):
    db = open_world(tmp_path, "New World-1")
    db.append(KEY, _line("kept"))
    db.close()

    with contextlib.closing(open_world(tmp_path, "New World-1")) as reopened:
        assert reopened.load(KEY, 10) == [_line("kept")]


def test_two_worlds_are_two_separate_files(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "world-a")) as first:
        first.append(KEY, _line("only in a"))
    with contextlib.closing(open_world(tmp_path, "world-b")) as second:
        assert second.load(KEY, 10) == []

    assert len(list((tmp_path / "worlds").glob("*.sqlite"))) == 2


def test_a_hostile_world_name_stays_inside_the_data_folder(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "../../x")):
        pass

    files = list(tmp_path.rglob("*.sqlite"))
    assert len(files) == 1
    assert files[0].parent == tmp_path / "worlds"


def test_schema_version_is_seven(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")):
        pass

    files = list((tmp_path / "worlds").glob("*.sqlite"))
    with contextlib.closing(sqlite3.connect(files[0])) as connection:
        assert connection.execute("PRAGMA user_version").fetchone()[0] == 7


def test_a_game_event_line_keeps_its_system_flag_across_a_reopen(tmp_path: Path):
    event = ConversationLine("Luciano", "Luciano hit you.", from_npc=False, system=True)
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        db.append(KEY, event)

    with contextlib.closing(open_world(tmp_path, "New World-1")) as reopened:
        assert reopened.load(KEY, 10) == [event]


def test_a_version_one_file_is_upgraded_and_keeps_its_rows(tmp_path: Path):
    path = tmp_path / "old.sqlite"
    # Built the way version 1 wrote it: the first migration only, with no system column.
    with contextlib.closing(sqlite3.connect(path)) as connection:
        connection.executescript(MIGRATIONS[0] + "PRAGMA user_version = 1;")
        connection.execute(
            "INSERT INTO messages (conversation, speaker, text, from_npc) VALUES (?, ?, ?, ?)",
            (KEY, "Luciano", "kept", 0),
        )
        connection.commit()

    with contextlib.closing(WorldDatabase(path)) as upgraded:
        assert upgraded.load(KEY, 10) == [_line("kept")]


PLAYER = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"


def test_a_remembered_note_is_listed_as_claimed(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        assert db.remember(PLAYER, "name", "Lu") == NOTED

        assert db.list(PLAYER) == [Memory("name", "Lu", claimed=True)]


def test_the_same_key_overwrites_the_text_and_keeps_one_note(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        db.remember(PLAYER, "name", "Lu")
        db.remember(PLAYER, "name", "Luciano")

        assert db.list(PLAYER) == [Memory("name", "Luciano", claimed=True)]


def test_a_new_key_past_the_cap_drops_the_oldest_note(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        for number in range(MAX_MEMORIES_PER_PLAYER + 1):
            db.remember(PLAYER, f"key{number}", "note")

        keys = [memory.key for memory in db.list(PLAYER)]
        assert len(keys) == MAX_MEMORIES_PER_PLAYER
        assert "key0" not in keys
        assert keys[-1] == f"key{MAX_MEMORIES_PER_PLAYER}"


def test_an_overlong_key_or_text_is_refused_and_nothing_is_stored(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        assert db.remember(PLAYER, "k" * (MAX_KEY_LENGTH + 1), "text") == TOO_LONG
        assert db.remember(PLAYER, "name", "t" * (MAX_TEXT_LENGTH + 1)) == TOO_LONG
        assert db.remember(PLAYER, "name", "   ") == "refused: empty"

        assert db.list(PLAYER) == []


def test_forget_removes_the_note_and_a_missing_key_is_refused(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        db.remember(PLAYER, "name", "Lu")

        assert db.forget(PLAYER, "name") == FORGOTTEN
        assert db.forget(PLAYER, "name") == NO_SUCH_NOTE
        assert db.list(PLAYER) == []


def test_notes_are_kept_per_player(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        db.remember(PLAYER, "name", "Lu")

        assert db.list("someone-else") == []


def test_notes_survive_closing_and_reopening(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        db.remember(PLAYER, "name", "Lu")

    with contextlib.closing(open_world(tmp_path, "New World-1")) as reopened:
        assert reopened.list(PLAYER) == [Memory("name", "Lu", claimed=True)]


def test_a_version_two_file_is_upgraded_and_keeps_its_chat(tmp_path: Path):
    path = tmp_path / "v2.sqlite"
    # Built the way version 2 wrote it: the first two migrations, with the chat rows already there.
    with contextlib.closing(sqlite3.connect(path)) as connection:
        connection.executescript(MIGRATIONS[0] + MIGRATIONS[1] + "PRAGMA user_version = 2;")
        connection.execute(
            "INSERT INTO messages (conversation, speaker, text, from_npc) VALUES (?, ?, ?, ?)",
            (KEY, "Luciano", "kept", 0),
        )
        connection.commit()

    with contextlib.closing(WorldDatabase(path)) as upgraded:
        assert upgraded.load(KEY, 10) == [_line("kept")]
        assert upgraded.remember(PLAYER, "name", "Lu") == NOTED
        assert upgraded.list(PLAYER) == [Memory("name", "Lu", claimed=True)]


def test_a_version_four_file_is_upgraded_and_keeps_its_rows(tmp_path: Path):
    path = tmp_path / "v4.sqlite"
    # Built the way version 4 wrote it: the first four migrations, with chat and a note in place.
    with contextlib.closing(sqlite3.connect(path)) as connection:
        connection.executescript("".join(MIGRATIONS[:4]) + "PRAGMA user_version = 4;")
        connection.execute(
            "INSERT INTO messages (conversation, speaker, text, from_npc) VALUES (?, ?, ?, ?)",
            (KEY, "Luciano", "kept", 0),
        )
        connection.commit()
    with contextlib.closing(WorldDatabase(path)) as db:
        db.remember(PLAYER, "name", "Lu")

    with contextlib.closing(WorldDatabase(path)) as upgraded:
        assert upgraded.load(KEY, 10) == [_line("kept")]
        assert upgraded.list(PLAYER) == [Memory("name", "Lu", claimed=True)]
        assert upgraded.summary(KEY) is None


def test_a_saved_summary_is_read_back_and_replaced(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        db.save_summary(KEY, "First.", 4)
        db.save_summary(KEY, "Second.", 9)

        assert db.summary(KEY) == ("Second.", 9)


def test_lines_outside_window_leave_out_the_newest_window(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        for number in range(25):
            db.append(KEY, _line(f"line {number}"))

        older = db.lines_outside_window(KEY, 0, 20)

    assert [row_id for row_id, _ in older] == [1, 2, 3, 4, 5]
    assert [line.text for _, line in older] == [f"line {number}" for number in range(5)]


def test_lines_outside_window_start_after_the_given_id(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        for number in range(25):
            db.append(KEY, _line(f"line {number}"))

        assert [row_id for row_id, _ in db.lines_outside_window(KEY, 3, 20)] == [4, 5]


def test_lines_outside_window_count_only_their_own_conversation(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        for number in range(25):
            db.append("player:other", _line(f"other {number}"))
        db.append(KEY, _line("mine"))

        assert db.lines_outside_window(KEY, 0, 20) == []


def test_a_version_five_file_is_upgraded_and_keeps_its_rows(tmp_path: Path):
    path = tmp_path / "v5.sqlite"
    # Built the way version 5 wrote it: the first five migrations, with chat, a note and a summary.
    with contextlib.closing(sqlite3.connect(path)) as connection:
        connection.executescript("".join(MIGRATIONS[:5]) + "PRAGMA user_version = 5;")
        connection.execute(
            "INSERT INTO messages (conversation, speaker, text, from_npc) VALUES (?, ?, ?, ?)",
            (KEY, "Luciano", "kept", 0),
        )
        connection.commit()
    with contextlib.closing(WorldDatabase(path)) as db:
        db.remember(PLAYER, "name", "Lu")
        db.save_summary(KEY, "Talked.", 1)

    with contextlib.closing(WorldDatabase(path)) as upgraded:
        assert upgraded.load(KEY, 10) == [_line("kept")]
        assert upgraded.list(PLAYER) == [Memory("name", "Lu", claimed=True)]
        assert upgraded.summary(KEY) == ("Talked.", 1)
        assert upgraded.set_goal("get the bakery rebuilt", None).result == f"{GOAL_SET}: id 1"


def test_a_goal_is_created_active_and_listed_with_its_id(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        assert (
            db.set_goal("make luneto10 pay back the emeralds", PLAYER).result == f"{GOAL_SET}: id 1"
        )

        assert db.active_goals() == [Goal(1, "make luneto10 pay back the emeralds", PLAYER)]


def test_a_goal_without_a_player_keeps_no_player(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        db.set_goal("get the bakery rebuilt", None)
        assert db.active_goals() == [Goal(1, "get the bakery rebuilt", None)]


def test_goals_past_the_cap_are_refused_and_nothing_is_stored(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        for number in range(MAX_ACTIVE_GOALS):
            assert db.set_goal(f"goal {number}", None).result.startswith(GOAL_SET)

        assert db.set_goal("one too many", None).result == TOO_MANY_GOALS
        assert len(db.active_goals()) == MAX_ACTIVE_GOALS


def test_ending_a_goal_frees_a_slot_for_a_new_one(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        for number in range(MAX_ACTIVE_GOALS):
            db.set_goal(f"goal {number}", None)
        db.update_goal(1, "completed")

        assert db.set_goal("a new one", None).result.startswith(GOAL_SET)


def test_an_empty_or_overlong_goal_is_refused(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        assert db.set_goal("   ", None).result == EMPTY
        assert db.set_goal("g" * (MAX_TEXT_LENGTH + 1), None).result == TOO_LONG

        assert db.active_goals() == []


def test_updating_a_goal_ends_it_and_a_bad_id_or_status_is_refused(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        db.set_goal("get the bakery rebuilt", None)
        assert db.update_goal(1, "completed") == GOAL_UPDATED
        assert db.active_goals() == []
        assert db.update_goal(99, "failed") == NO_SUCH_GOAL
        assert db.update_goal(1, "active") == BAD_STATUS


def test_goals_survive_closing_and_reopening(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")) as db:
        db.set_goal("get the bakery rebuilt", PLAYER)
    with contextlib.closing(open_world(tmp_path, "New World-1")) as reopened:
        assert reopened.active_goals() == [Goal(1, "get the bakery rebuilt", PLAYER)]
