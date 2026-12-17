"""The chat lines of each world, in one SQLite file per world, so they survive a backend restart."""

import hashlib
import logging
import sqlite3
import weakref
from pathlib import Path
from typing import Final

from machiavillager.application.prompt_builder import ConversationLine

logger = logging.getLogger(__name__)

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
)


class WorldDatabase:
    """Chat lines of one world, kept in SQLite. Implements the ConversationLog port."""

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
