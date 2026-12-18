import contextlib
import sqlite3
from pathlib import Path

from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.infrastructure.world_memory import MIGRATIONS, WorldDatabase, open_world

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


def test_schema_version_is_two(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "New World-1")):
        pass

    files = list((tmp_path / "worlds").glob("*.sqlite"))
    with contextlib.closing(sqlite3.connect(files[0])) as connection:
        assert connection.execute("PRAGMA user_version").fetchone()[0] == 2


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
