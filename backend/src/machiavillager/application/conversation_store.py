"""Recent dialogue per conversation, kept in memory. CP7 (#72) saves it per world.

Time is passed in by the caller, so tests control it and this module never reads a clock.
"""

from typing import Final

from machiavillager.application.ports import ConversationLog
from machiavillager.application.prompt_builder import ConversationLine

# Only the newest lines reach the prompt, so a long chat cannot grow it without limit. Twenty is
# what Verity keeps: enough to remember what was just said and done, small enough to stay cheap.
MAX_LINES: Final = 20
# Optional: a conversation with no line for this long is over. Off by default, so he does not forget
# a chat because the player went quiet for a minute.
SILENCE_SECONDS: Final = 60.0
# The most conversations kept at once. Past it the one written to longest ago is dropped, so memory
# cannot grow with every new conversation key. Generous: a player never notices it below this.
MAX_CONVERSATIONS: Final = 256


# How his own lines are named in every thread he shares with a player.
NPC_SPEAKER: Final = "Machiavillager"


def player_key(player_uuid: str) -> str:
    """The thread of one player: chat, game events and meetings all write to it."""

    return f"player:{player_uuid}"


class ConversationStore:
    """Keeps the last lines of each conversation, up to a cap of conversations."""

    def __init__(
        self, silence_seconds: float | None = None, max_conversations: int = MAX_CONVERSATIONS
    ) -> None:
        self._silence_seconds = silence_seconds
        self._max_conversations = max_conversations
        self._lines: dict[str, list[ConversationLine]] = {}
        self._last_at: dict[str, float] = {}
        # Kept apart from _last_at so the gap survives expiry: a long silence is what it measures.
        self._last_player_at: dict[str, float] = {}
        self._gap: dict[str, float | None] = {}
        self._log: ConversationLog | None = None

    def attach(self, log: ConversationLog | None) -> None:
        """Sets the log for lines across restarts. Clears memory: a new world starts empty."""

        self._log = log
        self._lines.clear()
        self._last_at.clear()
        self._last_player_at.clear()
        self._gap.clear()

    def add(self, key: str, line: ConversationLine, now: float) -> None:
        # Read before _expire runs, because the gap is measured against the player's previous line.
        # A game event is not the player speaking, so it never counts toward the gap.
        if not line.from_npc and not line.system:
            previous = self._last_player_at.get(key)
            self._gap[key] = None if previous is None else now - previous
            # Popped and put back, so the front is the player written to longest ago.
            self._last_player_at.pop(key, None)
            self._last_player_at[key] = now
            self._trim_gaps()

        # An old conversation is cleared first, so a late line never joins a finished thread.
        self._expire(key, now)
        # Loaded before the append, or after a restart the new line would start a thread of one.
        self._hydrate(key, now)
        # Popped and put back, so the dict stays in write order and its first key is the oldest.
        lines = self._lines.pop(key, [])
        lines.append(line)
        del lines[:-MAX_LINES]
        self._lines[key] = lines
        self._last_at[key] = now
        if self._log is not None:
            self._log.append(key, line)

        # A dict keeps insertion order, so the front is the conversation written to longest ago.
        while len(self._lines) > self._max_conversations:
            oldest = next(iter(self._lines))
            del self._lines[oldest]
            del self._last_at[oldest]
            self._last_player_at.pop(oldest, None)
            self._gap.pop(oldest, None)

    def forget_all(self) -> None:
        """Drop every conversation held in memory; the world store wipes the saved log."""

        self._lines.clear()
        self._last_at.clear()
        self._last_player_at.clear()
        self._gap.clear()

    def recent(self, key: str, now: float) -> list[ConversationLine]:
        self._expire(key, now)
        self._hydrate(key, now)
        return list(self._lines.get(key, []))

    def _hydrate(self, key: str, now: float) -> None:
        # Only a key with nothing in memory reads the log, so a live thread is never reloaded.
        if self._log is None or key in self._lines:
            return
        lines = self._log.load(key, MAX_LINES)
        if lines:
            self._lines[key] = lines
            self._last_at[key] = now

    def gap_seconds(self, key: str) -> float | None:
        """Seconds from the player's previous line to their last one; None until they have two."""

        return self._gap.get(key)

    def _trim_gaps(self) -> None:
        # Capped apart from the lines: a key that expired by silence keeps its gap, so only age
        # can drop it, or the two dicts would grow with every conversation ever started.
        while len(self._last_player_at) > self._max_conversations:
            oldest = next(iter(self._last_player_at))
            del self._last_player_at[oldest]
            self._gap.pop(oldest, None)

    def _expire(self, key: str, now: float) -> None:
        # Silence is measured from the newest line, so an active thread never expires mid-talk.
        last_at = self._last_at.get(key)
        if (
            self._silence_seconds is None
            or last_at is None
            or now - last_at <= self._silence_seconds
        ):
            return
        self._lines.pop(key, None)
        self._last_at.pop(key, None)
