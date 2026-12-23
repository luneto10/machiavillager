"""The chat lines of each world, in one SQLite file per world, so they survive a backend restart."""

import hashlib
import logging
import re
import sqlite3
import weakref
from pathlib import Path
from typing import Final

from machiavillager.application.ports import (
    Epithet,
    Goal,
    GoalSet,
    Hearsay,
    Memory,
    Moment,
    Promise,
)
from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.domain.protocol.actions import MAX_DIARY_ENTRIES
from machiavillager.domain.protocol.common import (
    ITEM_ID_PATTERN,
    MAX_DEBT_AMOUNT,
    MIN_DEBT_AMOUNT,
)
from machiavillager.domain.story import (
    MAX_MOMENT_LENGTH,
    MAX_MOMENTS,
    chronicle_with,
    epithet_fits,
)
from machiavillager.infrastructure.world_schema import MIGRATIONS

logger = logging.getLogger(__name__)

# The notes he keeps about one player: a short key, a short text, and a cap on how many at once.
MAX_KEY_LENGTH: Final = 40
MAX_TEXT_LENGTH: Final = 200
MAX_MEMORIES_PER_PLAYER: Final = 20
# His goals across the whole world: a short list he works on at once.
MAX_ACTIVE_GOALS: Final = 5
# What other players said about one player, newest first: the few shown to that player.
HEARSAY_KEPT: Final = 5
# Promises and threats he has open with one player; past the cap the oldest lapses.
MAX_ACTIVE_PROMISES: Final = 5
PROMISE_KINDS: Final = ("promise", "threat")
# Caught lies are our own notes under this prefix, so a note the model writes may not use it.
LIE_PREFIX: Final = "lie_"
# The Gazette gets the newest lines overheard on its day, no more than one report carries.
OVERHEARD_KEPT: Final = 8
# The Black Book keeps only the newest entries; the mod holds the same cap in its protocol.
BOOK_ENTRIES_KEPT: Final = 16

# What the model reads back from the memory tools; a refusal is said plainly, never hidden.
NOTED: Final = "noted"
FORGOTTEN: Final = "forgotten"
TOO_LONG: Final = "refused: too long"
EMPTY: Final = "refused: empty"
NO_SUCH_NOTE: Final = "refused: no such note"
GOAL_SET: Final = "goal set"
LIE_NOTED: Final = "noted: caught lying"
PROMISE_MADE: Final = "promise made"
RESERVED_KEY: Final = "refused: that key is reserved"
ABOUT_SELF: Final = "refused: a note about the player you are talking to has no about"
BAD_PROMISE_KIND: Final = "refused: kind must be promise or threat"
NO_SUCH_GOAL: Final = "refused: no such open request of this player"

EPITHET_SET: Final = "epithet set"
EPITHET_WORDS: Final = "refused: an epithet is 2 to 5 words"
MOMENT_KEPT: Final = "moment kept"
MOMENT_TOO_LONG: Final = f"refused: a moment is at most {MAX_MOMENT_LENGTH} characters"
MOMENTS_FULL: Final = (
    f"refused: you keep {MAX_MOMENTS} moments already; forget the weakest first with forget_moment"
)
NO_SUCH_MOMENT: Final = "refused: no such moment"

TOO_MANY_GOALS: Final = "refused: too many active goals"
DEBT_NEEDS_PLAYER: Final = "refused: a request needs the player's name"
DEBT_NEEDS_ITEM: Final = "refused: a request needs an item"
BAD_ITEM: Final = "refused: unknown item"
DEBT_NEEDS_AMOUNT: Final = "refused: a request needs an amount"
BAD_AMOUNT: Final = f"refused: amount must be {MIN_DEBT_AMOUNT} to {MAX_DEBT_AMOUNT}"

# Every table that holds what he remembers. A wipe empties them; the schema and its version stay.
WIPED_TABLES: Final[tuple[str, ...]] = (
    "messages",
    "memories",
    "summaries",
    "goals",
    "book",
    "promises",
    "epithets",
    "moments",
    "chronicle",
    "diary",
    "gazette",
    "story_seed",
    "overheard",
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

    def diary_entries(self) -> list[tuple[int, str]]:
        # The mod holds the same cap, so only the newest days are sent.
        rows = self._connection.execute(
            "SELECT day, text FROM diary ORDER BY day DESC LIMIT ?", (MAX_DIARY_ENTRIES,)
        ).fetchall()
        return [(day, text) for day, text in reversed(rows)]

    def days_to_write(self, before_day: int, limit: int) -> list[tuple[int, str]]:
        # Only days before the current one: today is still being played, so it is not finished.
        rows = self._connection.execute(
            "SELECT day, text FROM chronicle WHERE day < ? AND day NOT IN"
            " (SELECT day FROM diary) ORDER BY day LIMIT ?",
            (before_day, limit),
        ).fetchall()
        return [(day, text) for day, text in rows]

    def save_diary_entry(self, day: int, text: str) -> None:
        self._connection.execute(
            "INSERT INTO diary (day, text) VALUES (?, ?)"
            " ON CONFLICT (day) DO UPDATE SET text = excluded.text",
            (day, text),
        )
        self._connection.commit()

    def gazette_due(self, before_day: int) -> tuple[int, str] | None:
        # A day on which something was only overheard has news too.
        row = self._connection.execute(
            "SELECT days.day, COALESCE(chronicle.text, '') FROM"
            " (SELECT day FROM chronicle UNION SELECT day FROM overheard) AS days"
            " LEFT JOIN chronicle ON chronicle.day = days.day"
            " WHERE days.day < ? AND days.day > COALESCE((SELECT MAX(day) FROM gazette), -1)"
            " ORDER BY days.day DESC LIMIT 1",
            (before_day,),
        ).fetchone()
        return None if row is None else (row[0], row[1])

    def overhear(self, day: int, name: str, line: str) -> None:
        with self._connection:
            self._connection.execute(
                "INSERT INTO overheard (day, name, line) VALUES (?, ?, ?)", (day, name, line)
            )

    def overheard(self, day: int) -> list[tuple[str, str]]:
        rows = self._connection.execute(
            "SELECT name, line FROM overheard WHERE day = ? ORDER BY id DESC LIMIT ?",
            (day, OVERHEARD_KEPT),
        ).fetchall()
        # Read newest first so LIMIT keeps the newest lines; reversed gives the oldest-first order.
        return [(name, line) for name, line in reversed(rows)]

    def save_gazette(self, day: int) -> int:
        with self._connection:
            row = self._connection.execute(
                "INSERT INTO gazette (day, edition)"
                " VALUES (?, (SELECT COALESCE(MAX(edition), 0) + 1 FROM gazette))"
                " RETURNING edition",
                (day,),
            ).fetchone()
        return row[0]

    def story_seed(self) -> str | None:
        row = self._connection.execute("SELECT text FROM story_seed WHERE id = 1").fetchone()
        return None if row is None else row[0]

    def save_story_seed(self, text: str) -> None:
        with self._connection:
            self._connection.execute(
                "INSERT INTO story_seed (id, text) VALUES (1, ?)"
                " ON CONFLICT (id) DO UPDATE SET text = excluded.text",
                (text,),
            )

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
    def moments(self, player: str) -> list[Moment]:
        rows = self._connection.execute(
            "SELECT id, day, text FROM moments WHERE player = ? ORDER BY id", (player,)
        ).fetchall()
        return [Moment(moment_id, day, text) for moment_id, day, text in rows]

    def chronicle_recent(self, limit: int) -> list[tuple[int, str]]:
        rows = self._connection.execute(
            "SELECT day, text FROM chronicle ORDER BY day DESC LIMIT ?", (limit,)
        ).fetchall()
        # Read newest first so LIMIT keeps the newest days; reversed gives the oldest-first order.
        return [(day, text) for day, text in reversed(rows)]

    # Above list(): once that method exists, the name list in an annotation means the method.
    def request_history(self, player_name: str) -> list[tuple[str, int, int, str]]:
        rows = self._connection.execute(
            "SELECT item, amount, COALESCE(paid, 0), status FROM goals"
            " WHERE player = ? COLLATE NOCASE AND item IS NOT NULL ORDER BY id",
            (player_name,),
        ).fetchall()
        return [(item, amount, paid, status) for item, amount, paid, status in rows]

    def active_goals(self) -> list[Goal]:
        rows = self._connection.execute(
            "SELECT id, text, player, item, amount, paid, due_day FROM goals"
            + " WHERE status = 'active' ORDER BY id"
        ).fetchall()
        return [
            Goal(goal_id, text, player, item=item, amount=amount, paid=paid, due_day=due_day)
            for goal_id, text, player, item, amount, paid, due_day in rows
        ]

    def hearsay(self, about: str) -> list[Hearsay]:
        rows = self._connection.execute(
            "SELECT source, text FROM memories WHERE about COLLATE NOCASE = ?"
            " ORDER BY updated_at DESC, rowid DESC LIMIT ?",
            (about.strip(), HEARSAY_KEPT),
        ).fetchall()
        return [Hearsay(source, text) for source, text in rows]

    def remember(
        self,
        player: str,
        key: str,
        text: str,
        *,
        about: str | None = None,
        source: str | None = None,
    ) -> str:
        key, text = key.strip(), text.strip()
        about = (about or "").strip() or None
        if not key or not text:
            return EMPTY
        if len(key) > MAX_KEY_LENGTH or len(text) > MAX_TEXT_LENGTH:
            return TOO_LONG
        if key.startswith(LIE_PREFIX):
            return RESERVED_KEY
        if about is None:
            self._put(player, key, text, claimed=True, about=None, source=None)
            return NOTED

        if len(about) > MAX_KEY_LENGTH:
            return TOO_LONG
        if source is not None and about.casefold() == source.casefold():
            return ABOUT_SELF
        # The subject is part of the stored key, so notes about two players never collide.
        self._put(player, f"{about} / {key}", text, claimed=True, about=about, source=source)
        return NOTED

    def forget(self, player: str, key: str) -> str:
        key = key.strip()
        if key.startswith(LIE_PREFIX):
            return NO_SUCH_NOTE
        cursor = self._connection.execute(
            "DELETE FROM memories WHERE player = ? AND key = ? AND about IS NULL", (player, key)
        )
        self._connection.commit()
        return FORGOTTEN if cursor.rowcount else NO_SUCH_NOTE

    def call_out_lie(self, player: str, claim: str, fact: str) -> str:
        claim, fact = claim.strip(), fact.strip()
        if not claim or not fact:
            return EMPTY
        text = f"caught lying: {claim} vs {fact}"
        if len(text) > MAX_TEXT_LENGTH:
            return TOO_LONG
        # A system note, not the player's words: the model never wrote it from what was said.
        key = f"{LIE_PREFIX}{self._last_lie_number(player) + 1}"
        self._put(player, key, text, claimed=False, about=None, source=None)
        return LIE_NOTED

    def caught_lies(self, player: str) -> int:
        return self._connection.execute(
            "SELECT COUNT(*) FROM memories WHERE player = ? AND about IS NULL AND key GLOB ?",
            (player, f"{LIE_PREFIX}*"),
        ).fetchone()[0]

    def make_promise(
        self, player: str, name: str, kind: str, text: str, goal_id: int | None
    ) -> str:
        text = text.strip()
        if kind not in PROMISE_KINDS:
            return BAD_PROMISE_KIND
        if not text:
            return EMPTY
        if len(text) > MAX_TEXT_LENGTH:
            return TOO_LONG
        if goal_id is not None and not self._open_request_of(name, goal_id):
            return NO_SUCH_GOAL

        active = self._connection.execute(
            "SELECT COUNT(*) FROM promises WHERE player = ? AND status = 'active'", (player,)
        ).fetchone()[0]
        if active >= MAX_ACTIVE_PROMISES:
            # The oldest lapses, so the newest promise always fits.
            self._connection.execute(
                "UPDATE promises SET status = 'expired' WHERE id = (SELECT id FROM promises"
                " WHERE player = ? AND status = 'active' ORDER BY id LIMIT 1)",
                (player,),
            )
        self._connection.execute(
            "INSERT INTO promises (player, kind, text, goal_id, status)"
            " VALUES (?, ?, ?, ?, 'active')",
            (player, kind, text, goal_id),
        )
        self._connection.commit()
        return PROMISE_MADE

    def active_promises(self, player: str) -> list[Promise]:
        rows = self._connection.execute(
            "SELECT id, kind, text, goal_id FROM promises WHERE player = ? AND status = 'active'"
            " ORDER BY id",
            (player,),
        ).fetchall()
        return [Promise(row_id, kind, text, goal_id) for row_id, kind, text, goal_id in rows]

    def keep_promises(self, goal_id: int) -> list[Promise]:
        # Read before the update, so the promises returned are the ones this request just closed.
        rows = self._connection.execute(
            "SELECT id, kind, text, goal_id FROM promises WHERE goal_id = ? AND status = 'active'"
            " ORDER BY id",
            (goal_id,),
        ).fetchall()
        self._connection.execute(
            "UPDATE promises SET status = 'kept' WHERE goal_id = ? AND status = 'active'",
            (goal_id,),
        )
        self._connection.commit()
        return [Promise(row_id, kind, text, goal_id) for row_id, kind, text, goal_id in rows]

    # Below every method that returns a list[...]: once list() exists, that name means the method.
    def list(self, player: str) -> list[Memory]:
        # Hearsay is listed under its subject, never among the speaker's own notes.
        rows = self._connection.execute(
            "SELECT key, text, claimed FROM memories WHERE player = ? AND about IS NULL"
            " ORDER BY updated_at, rowid",
            (player,),
        ).fetchall()
        return [Memory(key, text, claimed=bool(claimed)) for key, text, claimed in rows]

    def _open_request_of(self, name: str, goal_id: int) -> bool:
        return (
            self._connection.execute(
                "SELECT 1 FROM goals WHERE id = ? AND player = ? AND status = 'active'",
                (goal_id, name),
            ).fetchone()
            is not None
        )

    def _last_lie_number(self, player: str) -> int:
        return self._connection.execute(
            "SELECT COALESCE(MAX(CAST(SUBSTR(key, ?) AS INTEGER)), 0) FROM memories"
            " WHERE player = ? AND about IS NULL AND key GLOB ?",
            (len(LIE_PREFIX) + 1, player, f"{LIE_PREFIX}*"),
        ).fetchone()[0]

    def _put(
        self,
        player: str,
        key: str,
        text: str,
        *,
        claimed: bool,
        about: str | None,
        source: str | None,
    ) -> None:
        exists = self._connection.execute(
            "SELECT 1 FROM memories WHERE player = ? AND key = ?", (player, key)
        ).fetchone()
        if exists is None:
            self._make_room(player)
        # A note with the same key is overwritten in place, so it keeps its key and only its text,
        # provenance and time change.
        self._connection.execute(
            "INSERT INTO memories (player, key, text, claimed, updated_at, about, source)"
            " VALUES (?, ?, ?, ?, unixepoch(), ?, ?)"
            " ON CONFLICT (player, key) DO UPDATE SET"
            " text = excluded.text, claimed = excluded.claimed, updated_at = excluded.updated_at,"
            " about = excluded.about, source = excluded.source",
            (player, key, text, int(claimed), about, source),
        )
        self._connection.commit()

    def set_goal(
        self, text: str, player: str | None, item: str | None, amount: int | None
    ) -> GoalSet:
        text = text.strip()
        player = (player or "").strip() or None
        if not text:
            return GoalSet(EMPTY, None)
        if len(text) > MAX_TEXT_LENGTH:
            return GoalSet(TOO_LONG, None)
        # A request names who owes, what, and how much: every goal of his is one of these now.
        if player is None:
            return GoalSet(DEBT_NEEDS_PLAYER, None)
        if item is None:
            return GoalSet(DEBT_NEEDS_ITEM, None)
        if not re.fullmatch(ITEM_ID_PATTERN, item):
            return GoalSet(BAD_ITEM, None)
        if amount is None:
            return GoalSet(DEBT_NEEDS_AMOUNT, None)
        if not MIN_DEBT_AMOUNT <= amount <= MAX_DEBT_AMOUNT:
            return GoalSet(BAD_AMOUNT, None)
        active = self._connection.execute(
            "SELECT COUNT(*) FROM goals WHERE status = 'active'"
        ).fetchone()[0]
        if active >= MAX_ACTIVE_GOALS:
            return GoalSet(TOO_MANY_GOALS, None)

        cursor = self._connection.execute(
            "INSERT INTO goals (text, status, player, item, amount, updated_at)"
            " VALUES (?, 'active', ?, ?, ?, unixepoch())",
            (text, player, item, amount),
        )
        self._connection.commit()
        goal_id = cursor.lastrowid
        return GoalSet(f"{GOAL_SET}: id {goal_id}", goal_id)

    def discard_goal(self, goal_id: int) -> None:
        self._connection.execute("DELETE FROM goals WHERE id = ?", (goal_id,))
        self._connection.commit()

    def set_due_day(self, goal_id: int, day: int) -> None:
        self._connection.execute("UPDATE goals SET due_day = ? WHERE id = ?", (day, goal_id))
        self._connection.commit()

    def pay_debt(self, goal_id: int, amount: int, status: str, remaining: int | None = None) -> int:
        if remaining is None:
            self._connection.execute(
                "UPDATE goals SET paid = paid + ?, status = ?, updated_at = unixepoch()"
                " WHERE id = ?",
                (amount, status, goal_id),
            )
        else:
            # The game's own count of what is left is the truth, so a lost event never skews it.
            self._connection.execute(
                "UPDATE goals SET paid = MAX(0, COALESCE(amount, 0) - ?), status = ?,"
                " updated_at = unixepoch() WHERE id = ?",
                (remaining, status, goal_id),
            )
        self._connection.commit()
        # The total paid so far: a request paid in full names the whole of what was asked.
        row = self._connection.execute("SELECT paid FROM goals WHERE id = ?", (goal_id,)).fetchone()
        return 0 if row is None else row[0]

    def has_lines(self, key: str) -> bool:
        row = self._connection.execute(
            "SELECT 1 FROM messages WHERE conversation = ? LIMIT 1", (key,)
        ).fetchone()
        return row is not None

    def epithet(self, player: str) -> Epithet | None:
        row = self._connection.execute(
            "SELECT text, previous FROM epithets WHERE player = ?", (player,)
        ).fetchone()
        return None if row is None else Epithet(row[0], row[1])

    def set_epithet(self, player: str, text: str, day: int | None) -> str:
        text = text.strip()
        if not epithet_fits(text):
            return EPITHET_WORDS
        # The upsert reads the row's old text before it is replaced, so that text becomes previous.
        self._connection.execute(
            "INSERT INTO epithets (player, text, previous, set_day) VALUES (?, ?, NULL, ?)"
            " ON CONFLICT (player) DO UPDATE SET"
            " previous = epithets.text, text = excluded.text, set_day = excluded.set_day",
            (player, text, day),
        )
        self._connection.commit()
        return EPITHET_SET

    def mark_moment(self, player: str, text: str, day: int | None) -> str:
        text = text.strip()
        if not text:
            return EMPTY
        if len(text) > MAX_MOMENT_LENGTH:
            return MOMENT_TOO_LONG
        count = self._connection.execute(
            "SELECT COUNT(*) FROM moments WHERE player = ?", (player,)
        ).fetchone()[0]
        if count >= MAX_MOMENTS:
            return MOMENTS_FULL
        cursor = self._connection.execute(
            "INSERT INTO moments (player, day, text) VALUES (?, ?, ?)", (player, day, text)
        )
        self._connection.commit()
        return f"{MOMENT_KEPT}: id {cursor.lastrowid}"

    def forget_moment(self, player: str, moment_id: int) -> str:
        cursor = self._connection.execute(
            "DELETE FROM moments WHERE player = ? AND id = ?", (player, moment_id)
        )
        self._connection.commit()
        return FORGOTTEN if cursor.rowcount else NO_SUCH_MOMENT

    def append_chronicle(self, day: int, line: str) -> None:
        row = self._connection.execute(
            "SELECT text FROM chronicle WHERE day = ?", (day,)
        ).fetchone()
        joined = chronicle_with(None if row is None else row[0], line)
        # A line that would pass the day's length is left out; the day keeps what it already has.
        if joined is None:
            return
        self._connection.execute(
            "INSERT INTO chronicle (day, text) VALUES (?, ?)"
            " ON CONFLICT (day) DO UPDATE SET text = excluded.text",
            (day, joined),
        )
        self._connection.commit()

    def note_day(self, day: int) -> None:
        with self._connection:
            self._connection.execute(
                "INSERT INTO world_day (id, day) VALUES (1, ?)"
                " ON CONFLICT(id) DO UPDATE SET day = excluded.day",
                (day,),
            )

    def last_day(self) -> int | None:
        row = self._connection.execute("SELECT day FROM world_day WHERE id = 1").fetchone()
        return None if row is None else row[0]

    def wipe(self) -> None:
        """Erase what he remembers of this world. One transaction, so a wipe is never half done."""

        with self._connection:
            for table in WIPED_TABLES:
                self._connection.execute(f"DELETE FROM {table}")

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
