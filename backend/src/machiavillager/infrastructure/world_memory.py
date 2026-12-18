"""The chat lines of each world, in one SQLite file per world, so they survive a backend restart."""

import hashlib
import logging
import sqlite3
import weakref
from pathlib import Path
from typing import Final

from machiavillager.application.ports import Goal, Memory
from machiavillager.application.prompt_builder import ConversationLine

logger = logging.getLogger(__name__)

# The notes he keeps about one player: a short key, a short text, and a cap on how many at once.
MAX_KEY_LENGTH: Final = 40
MAX_TEXT_LENGTH: Final = 200
MAX_MEMORIES_PER_PLAYER: Final = 20
# His goals across the whole world: a short list he works on at once.
MAX_ACTIVE_GOALS: Final = 5
# The Black Book keeps only the newest entries; the mod holds the same cap in its protocol.
BOOK_ENTRIES_KEPT: Final = 16
# What the model reads back from the memory tools; a refusal is said plainly, never hidden.
NOTED: Final = "noted"
FORGOTTEN: Final = "forgotten"
TOO_LONG: Final = "refused: too long"
EMPTY: Final = "refused: empty"
NO_SUCH_NOTE: Final = "refused: no such note"
GOAL_SET: Final = "goal set"
GOAL_UPDATED: Final = "goal updated"
TOO_MANY_GOALS: Final = "refused: too many active goals"
NO_SUCH_GOAL: Final = "refused: no such goal"
BAD_STATUS: Final = "refused: unknown status"
# A goal is created active; the model can only end one, so these are the statuses it may set.
GOAL_END_STATUSES: Final = ("completed", "failed", "abandoned")

# One entry per schema version: entry n takes the database from user_version n-1 to n. A later
# slice adds its change as the next entry, so an old file is upgraded when it is opened.
MIGRATIONS: Final[tuple[str, ...]] = (
    """
    CREATE TABLE messages (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        conversation TEXT NOT NULL,
        speaker TEXT NOT NULL,
        text TEXT NOT NULL,
        from_npc INTEGER NOT NULL,
        created_at REAL NOT NULL DEFAULT (unixepoch())
    );
    CREATE INDEX messages_by_conversation ON messages (conversation, id);
    """,
    "ALTER TABLE messages ADD COLUMN system INTEGER NOT NULL DEFAULT 0;",
    """
    CREATE TABLE memories (
        player TEXT NOT NULL,
        key TEXT NOT NULL,
        text TEXT NOT NULL,
        claimed INTEGER NOT NULL DEFAULT 1,
        updated_at REAL NOT NULL DEFAULT (unixepoch()),
        PRIMARY KEY (player, key)
    );
    """,
    """
    CREATE TABLE book (
        player TEXT PRIMARY KEY,
        name TEXT NOT NULL,
        text TEXT NOT NULL,
        updated_at REAL NOT NULL DEFAULT (unixepoch())
    );
    """,
    """
    CREATE TABLE summaries (
        conversation TEXT PRIMARY KEY,
        text TEXT NOT NULL,
        upto_id INTEGER NOT NULL,
        updated_at REAL NOT NULL DEFAULT (unixepoch())
    );
    """,
    """
    CREATE TABLE goals (
        id INTEGER PRIMARY KEY,
        text TEXT NOT NULL,
        status TEXT NOT NULL CHECK (status IN ('active','completed','failed','abandoned')),
        player TEXT,
        updated_at INTEGER NOT NULL
    );
    """,
)


class WorldDatabase:
    """Chat lines and notes of one world, kept in SQLite. Implements the ConversationLog and
    MemoryStore ports."""

    def __init__(self, path: Path) -> None:
        self._connection = sqlite3.connect(path, check_same_thread=False)
        # Closed when this object is collected too, so a database nobody closed does not leak.
        weakref.finalize(self, self._connection.close)
        self._connection.execute("PRAGMA journal_mode=WAL")
        self._migrate()

    def load(self, key: str, limit: int) -> list[ConversationLine]:
        rows = self._connection.execute(
            "SELECT speaker, text, from_npc, system FROM messages"
            " WHERE conversation = ? ORDER BY id DESC LIMIT ?",
            (key, limit),
        ).fetchall()
        # Read newest first so LIMIT keeps the newest rows; reversed gives the oldest-first order.
        return [
            ConversationLine(speaker, text, from_npc=bool(from_npc), system=bool(system))
            for speaker, text, from_npc, system in reversed(rows)
        ]

    def append(self, key: str, line: ConversationLine) -> None:
        self._connection.execute(
            "INSERT INTO messages (conversation, speaker, text, from_npc, system)"
            " VALUES (?, ?, ?, ?, ?)",
            (key, line.speaker, line.text, int(line.from_npc), int(line.system)),
        )
        self._connection.commit()

    def close(self) -> None:
        self._connection.close()

    # Above list(): once that method exists, the name list in an annotation means the method.
    def book_entries(self) -> list[tuple[str, str]]:
        rows = self._connection.execute(
            "SELECT name, text FROM book ORDER BY updated_at DESC, rowid DESC LIMIT ?",
            (BOOK_ENTRIES_KEPT,),
        ).fetchall()
        # Read newest first so LIMIT keeps the newest rows; reversed gives the oldest-first order.
        return [(name, text) for name, text in reversed(rows)]

    def save_book_entry(self, player: str, name: str, text: str) -> None:
        self._connection.execute(
            "INSERT INTO book (player, name, text, updated_at) VALUES (?, ?, ?, unixepoch())"
            " ON CONFLICT (player) DO UPDATE SET"
            " name = excluded.name, text = excluded.text, updated_at = excluded.updated_at",
            (player, name, text),
        )
        self._connection.commit()

    def summary(self, key: str) -> tuple[str, int] | None:
        row = self._connection.execute(
            "SELECT text, upto_id FROM summaries WHERE conversation = ?", (key,)
        ).fetchone()
        return None if row is None else (row[0], row[1])

    def save_summary(self, key: str, text: str, upto_id: int) -> None:
        self._connection.execute(
            "INSERT INTO summaries (conversation, text, upto_id, updated_at)"
            " VALUES (?, ?, ?, unixepoch())"
            " ON CONFLICT (conversation) DO UPDATE SET"
            " text = excluded.text, upto_id = excluded.upto_id, updated_at = excluded.updated_at",
            (key, text, upto_id),
        )
        self._connection.commit()

    def lines_outside_window(
        self, key: str, after_id: int, window: int
    ) -> list[tuple[int, ConversationLine]]:
        # The newest window rows are the prompt's own lines, so the summary only covers the rest.
        rows = self._connection.execute(
            "SELECT id, speaker, text, from_npc, system FROM messages"
            " WHERE conversation = ? AND id > ?"
            " AND id NOT IN (SELECT id FROM messages WHERE conversation = ?"
            " ORDER BY id DESC LIMIT ?)"
            " ORDER BY id",
            (key, after_id, key, window),
        ).fetchall()
        return [
            (row_id, ConversationLine(speaker, text, from_npc=bool(from_npc), system=bool(system)))
            for row_id, speaker, text, from_npc, system in rows
        ]

    # Above list(): once that method exists, the name list in an annotation means the method.
    def active_goals(self) -> list[Goal]:
        rows = self._connection.execute(
            "SELECT id, text, player FROM goals WHERE status = 'active' ORDER BY id"
        ).fetchall()
        return [Goal(goal_id, text, player) for goal_id, text, player in rows]

    def list(self, player: str) -> list[Memory]:
        rows = self._connection.execute(
            "SELECT key, text, claimed FROM memories WHERE player = ? ORDER BY updated_at, rowid",
            (player,),
        ).fetchall()
        return [Memory(key, text, claimed=bool(claimed)) for key, text, claimed in rows]

    def remember(self, player: str, key: str, text: str) -> str:
        key, text = key.strip(), text.strip()
        if not key or not text:
            return EMPTY
        if len(key) > MAX_KEY_LENGTH or len(text) > MAX_TEXT_LENGTH:
            return TOO_LONG

        exists = self._connection.execute(
            "SELECT 1 FROM memories WHERE player = ? AND key = ?", (player, key)
        ).fetchone()
        if exists is None:
            self._make_room(player)
        # A note with the same key is overwritten in place, so it keeps its key and only its text
        # and time change. Every note is claimed: the model wrote it from what a player said.
        self._connection.execute(
            "INSERT INTO memories (player, key, text, claimed, updated_at)"
            " VALUES (?, ?, ?, 1, unixepoch())"
            " ON CONFLICT (player, key) DO UPDATE SET"
            " text = excluded.text, updated_at = excluded.updated_at",
            (player, key, text),
        )
        self._connection.commit()
        return NOTED

    def forget(self, player: str, key: str) -> str:
        cursor = self._connection.execute(
            "DELETE FROM memories WHERE player = ? AND key = ?", (player, key.strip())
        )
        self._connection.commit()
        return FORGOTTEN if cursor.rowcount else NO_SUCH_NOTE

    def set_goal(self, text: str, player: str | None) -> str:
        text = text.strip()
        player = (player or "").strip() or None
        if not text:
            return EMPTY
        if len(text) > MAX_TEXT_LENGTH:
            return TOO_LONG

        active = self._connection.execute(
            "SELECT COUNT(*) FROM goals WHERE status = 'active'"
        ).fetchone()[0]
        if active >= MAX_ACTIVE_GOALS:
            return TOO_MANY_GOALS

        cursor = self._connection.execute(
            "INSERT INTO goals (text, status, player, updated_at)"
            " VALUES (?, 'active', ?, unixepoch())",
            (text, player),
        )
        self._connection.commit()
        return f"{GOAL_SET}: id {cursor.lastrowid}"

    def update_goal(self, goal_id: int, status: str) -> str:
        if status not in GOAL_END_STATUSES:
            return BAD_STATUS

        cursor = self._connection.execute(
            "UPDATE goals SET status = ?, updated_at = unixepoch() WHERE id = ?",
            (status, goal_id),
        )
        self._connection.commit()
        return GOAL_UPDATED if cursor.rowcount else NO_SUCH_GOAL

    def _make_room(self, player: str) -> None:
        """Drop the player's oldest note when one more would pass the cap."""

        count = self._connection.execute(
            "SELECT COUNT(*) FROM memories WHERE player = ?", (player,)
        ).fetchone()[0]
        if count < MAX_MEMORIES_PER_PLAYER:
            return
        self._connection.execute(
            "DELETE FROM memories WHERE rowid = (SELECT rowid FROM memories WHERE player = ?"
            " ORDER BY updated_at, rowid LIMIT 1)",
            (player,),
        )

    def _migrate(self) -> None:
        current = self._connection.execute("PRAGMA user_version").fetchone()[0]
        for version, sql in enumerate(MIGRATIONS[current:], start=current + 1):
            # The version is bumped in the same script, so a database is never half-migrated.
            self._connection.executescript(
                f"BEGIN;\n{sql}\nPRAGMA user_version = {version};\nCOMMIT;"
            )


def open_world(data_dir: Path, world: str | None) -> WorldDatabase:
    # A hash, not the name, so a world name such as "../../x" can never form a path.
    name = hashlib.sha1((world or "default").encode("utf-8")).hexdigest()[:16]
    folder = data_dir / "worlds"
    folder.mkdir(parents=True, exist_ok=True)
    path = folder / f"{name}.sqlite"
    # Only the file name is logged: the world name and the chat text stay out of the log.
    logger.info("world memory opened: %s", path.name)
    return WorldDatabase(path)
