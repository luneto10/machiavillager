"""The schema of one world file: one entry per version, applied in order when it is opened."""

from typing import Final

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
    # A request is a goal for one item from one player: how many he asked for, how many were paid so
    # far, and the Minecraft day it is due (set once the game has tracked it).
    "ALTER TABLE goals ADD COLUMN item TEXT;"
    " ALTER TABLE goals ADD COLUMN amount INTEGER;"
    " ALTER TABLE goals ADD COLUMN paid INTEGER NOT NULL DEFAULT 0;"
    " ALTER TABLE goals ADD COLUMN due_day INTEGER;",
    # A note heard about another player: the subject is in about, the speaker is the source.
    "ALTER TABLE memories ADD COLUMN about TEXT; ALTER TABLE memories ADD COLUMN source TEXT;",
    # A promise or threat to a player; goal_id ties it to a request, whose end resolves it.
    """
    CREATE TABLE promises (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        player TEXT NOT NULL,
        kind TEXT NOT NULL CHECK (kind IN ('promise','threat')),
        text TEXT NOT NULL,
        goal_id INTEGER,
        status TEXT NOT NULL CHECK (status IN ('active','kept','expired')),
        created_at REAL NOT NULL DEFAULT (unixepoch())
    );
    CREATE INDEX promises_by_player ON promises (player, status);
    """,
    # What he calls a player: one name per player, and the name it replaced is kept as previous.
    """
    CREATE TABLE epithets (
        player TEXT PRIMARY KEY,
        text TEXT NOT NULL,
        previous TEXT,
        set_day INTEGER
    );
    """,
    # Defining moments he never forgets about a player; the id is what forget_moment names.
    """
    CREATE TABLE moments (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        player TEXT NOT NULL,
        day INTEGER,
        text TEXT NOT NULL,
        created_at REAL NOT NULL DEFAULT (unixepoch())
    );
    """,
    # One entry per game day, written from game events without a model.
    """
    CREATE TABLE chronicle (
        day INTEGER PRIMARY KEY,
        text TEXT NOT NULL
    );
    """,
    # His Emperor's Diary: one entry per game day, written by the model from that day's chronicle.
    """
    CREATE TABLE diary (
        day INTEGER PRIMARY KEY,
        text TEXT NOT NULL
    );
    """,
    # The latest game day the mod reported, one row, so the chronicle can date events right after
    # a restart. A wipe keeps it: the world's days go on.
    """
    CREATE TABLE world_day (
        id INTEGER PRIMARY KEY CHECK (id = 1),
        day INTEGER NOT NULL
    );
    """,
    # The secret story of this world, written once by the model from dice-picked ingredients.
    """
    CREATE TABLE story_seed (
        id INTEGER PRIMARY KEY CHECK (id = 1),
        text TEXT NOT NULL
    );
    """,
    # The days that have a Gazette edition; the text lives in the mod's save.
    """
    CREATE TABLE gazette (
        day INTEGER PRIMARY KEY,
        edition INTEGER NOT NULL
    );
    """,
    # What the informant overheard, by game day, for the Gazette's anonymous source.
    """
    CREATE TABLE overheard (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        day INTEGER NOT NULL,
        name TEXT NOT NULL,
        line TEXT NOT NULL
    );
    """,
)
