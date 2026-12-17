import contextlib
import sqlite3
from pathlib import Path

from machiavillager.infrastructure.world_memory import MIGRATIONS, WorldDatabase

PLAYER = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"


def test_a_version_three_file_is_upgraded_and_keeps_its_notes(tmp_path: Path):
    path = tmp_path / "v3.sqlite"
    # Built the way version 3 wrote it: the first three migrations, with a note already there.
    with contextlib.closing(sqlite3.connect(path)) as connection:
        connection.executescript("".join(MIGRATIONS[:3]) + "PRAGMA user_version = 3;")
        connection.execute(
            "INSERT INTO memories (player, key, text) VALUES (?, ?, ?)", (PLAYER, "name", "Lu")
        )
        connection.commit()

    with contextlib.closing(WorldDatabase(path)) as upgraded:
        assert [memory.key for memory in upgraded.list(PLAYER)] == ["name"]
        assert upgraded.book_entries() == []
        upgraded.save_book_entry(PLAYER, "Luciano", "Gave me a pie.")
        assert upgraded.book_entries() == [("Luciano", "Gave me a pie.")]


def test_saving_the_same_player_again_replaces_the_entry(tmp_path: Path):
    with contextlib.closing(WorldDatabase(tmp_path / "book.sqlite")) as db:
        db.save_book_entry(PLAYER, "Luciano", "First.")
        db.save_book_entry(PLAYER, "Luciano", "Second.")

        assert db.book_entries() == [("Luciano", "Second.")]


def test_the_book_keeps_the_newest_sixteen_entries_oldest_first(tmp_path: Path):
    with contextlib.closing(WorldDatabase(tmp_path / "book.sqlite")) as db:
        for index in range(17):
            db.save_book_entry(f"player-{index}", f"Player{index}", f"entry {index}")

        entries = db.book_entries()

    assert len(entries) == 16
    # The first one written is the oldest, so it is the one that drops off the book.
    assert entries[0] == ("Player1", "entry 1")
    assert entries[-1] == ("Player16", "entry 16")


def test_the_book_survives_closing_and_reopening(tmp_path: Path):
    path = tmp_path / "book.sqlite"
    with contextlib.closing(WorldDatabase(path)) as db:
        db.save_book_entry(PLAYER, "Luciano", "Kept.")

    with contextlib.closing(WorldDatabase(path)) as reopened:
        assert reopened.book_entries() == [("Luciano", "Kept.")]
