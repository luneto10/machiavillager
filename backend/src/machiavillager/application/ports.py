"""Ports the application layer needs from the outside world. Adapters live in api/bridge."""

from collections.abc import Awaitable, Callable
from dataclasses import dataclass
from typing import Protocol

from machiavillager.application.prompt_builder import ConversationLine, PromptMessage
from machiavillager.domain.action_gate import ActionKind
from machiavillager.domain.perception import Need
from machiavillager.domain.protocol import BackendAction, LineKind, TerminalStatus
from machiavillager.domain.protocol.common import (
    ItemId,
    NpcBand,
    NpcMood,
    NpcPhase,
    NpcSituation,
    QueryKind,
    ReplyAnswer,
)


class BridgeUnavailable(Exception):
    """No mod is connected, so an action cannot be sent right now."""


class ConversationLog(Protocol):
    """Keeps the chat lines of each conversation across restarts."""

    def load(self, key: str, limit: int) -> list[ConversationLine]:
        """Return at most limit of the newest lines, oldest first."""

    def append(self, key: str, line: ConversationLine) -> None:
        """Store one line at the end of its conversation."""


@dataclass(frozen=True)
class Memory:
    """One note he keeps about a player: a short key and the text of the note."""

    key: str
    text: str
    # True when the model wrote it from a player's words; a fact the system wrote would be False.
    claimed: bool


@dataclass(frozen=True)
class Goal:
    """One thing he wants to achieve, with the id the model uses to update it."""

    id: int
    text: str
    # The player the goal is about, or None when it is about no one in particular.
    player: str | None
    # The item he asked the player for, and how many of it; None when the goal is not a request.
    item: ItemId | None = None
    amount: int | None = None
    # The amount the player has paid toward the request so far.
    paid: int = 0
    # The Minecraft day the request runs out, once the game has tracked it; None until then.
    due_day: int | None = None


@dataclass(frozen=True)
class Hearsay:
    """Something another player said about the player it is read for. Claimed, never fact."""

    # The speaker who said it; None when the note has no source name.
    source: str | None
    # The claim as the speaker made it, about the subject, e.g. "stole bread".
    text: str


@dataclass(frozen=True)
class Promise:
    """A promise or a threat he made to a player, tied to a request when goal_id is set."""

    id: int
    # "promise" for a reward he will give, "threat" for a harm he will carry out.
    kind: str
    text: str
    goal_id: int | None


@dataclass(frozen=True)
class Epithet:
    """The short name he calls a player by, and the one he called them before, if any."""

    text: str
    previous: str | None


@dataclass(frozen=True)
class Moment:
    """One defining moment he keeps about a player, with the id he forgets it by."""

    id: int
    day: int | None
    text: str


@dataclass(frozen=True)
class GoalSet:
    """The result of creating a goal: what to read, and the id when a goal was made."""

    result: str
    goal_id: int | None


class MemoryStore(Protocol):
    """Keeps the notes he makes about each player and his goals, in the world's own file."""

    def overhear(self, day: int, name: str, line: str) -> None:
        """Keep a line the informant heard the player say on that day."""

    # Above list(): once that method exists, the name list in an annotation means the method.
    def moments(self, player: str) -> list[Moment]:
        """Return the moments kept about the player, oldest first."""

    def chronicle_recent(self, limit: int) -> list[tuple[int, str]]:
        """Return (day, text) of the newest chronicle days, oldest first."""

    # Above list(): once that method exists, the name list in an annotation means the method.
    def request_history(self, player_name: str) -> list[tuple[str, int, int, str]]:
        """Return (item, amount, paid, status) of every request made of the player, oldest first."""

    # Above list(): once that method exists, the name list in an annotation means the method.
    def active_goals(self) -> list[Goal]:
        """Return the goals still active, oldest first."""

    def remember(
        self,
        player: str,
        key: str,
        text: str,
        *,
        about: str | None = None,
        source: str | None = None,
    ) -> str:
        """Save a note, replacing the text of a note with the same key. Return what to read.

        With about, the note is hearsay: what source said about that other player.
        """

    def forget(self, player: str, key: str) -> str:
        """Delete the note with this key. Return the result to read."""

    def hearsay(self, about: str) -> list[Hearsay]:
        """Return what other players said about this player, newest first, a few at most."""

    def call_out_lie(self, player: str, claim: str, fact: str) -> str:
        """Record a caught lie as a system note on the player. Return what to read."""

    def caught_lies(self, player: str) -> int:
        """How many lies he has caught this player in."""

    def make_promise(
        self, player: str, name: str, kind: str, text: str, goal_id: int | None
    ) -> str:
        """Record a promise or threat; the oldest lapses past the cap. Return the result."""

    def active_promises(self, player: str) -> list[Promise]:
        """Return the player's open promises and threats, oldest first."""

    def keep_promises(self, goal_id: int) -> list[Promise]:
        """Mark the open promises tied to a request as kept. Return the ones marked."""

    # Last in the class: once list() exists, the name list in an annotation means the method.
    def list(self, player: str) -> list[Memory]:
        """Return the player's notes, oldest first."""

    def set_goal(
        self, text: str, player: str | None, item: str | None, amount: int | None
    ) -> GoalSet:
        """Create an active request: who owes, the item and the amount. Return what to read."""

    def discard_goal(self, goal_id: int) -> None:
        """Delete a goal that was made but could not be tracked in the game."""

    def set_due_day(self, goal_id: int, day: int) -> None:
        """Record the Minecraft day a request runs out, once the game tracks it."""

    def note_day(self, day: int) -> None:
        """Keep the latest Minecraft day the game reported."""

    def last_day(self) -> int | None:
        """The latest Minecraft day the game reported in this world, or None before any."""

    def pay_debt(self, goal_id: int, amount: int, status: str, remaining: int | None = None) -> int:
        """Add a payment to a request and set its status. Return the total paid so far."""

    def epithet(self, player: str) -> Epithet | None:
        """The short name he calls the player by, or None when he has none yet."""

    def set_epithet(self, player: str, text: str, day: int | None) -> str:
        """Name the player, keeping the old name as the previous one. Return what to read."""

    def mark_moment(self, player: str, text: str, day: int | None) -> str:
        """Keep a moment about the player, when there is room. Return what to read."""

    def forget_moment(self, player: str, moment_id: int) -> str:
        """Let go of one moment kept about the player. Return what to read."""

    def has_lines(self, key: str) -> bool:
        """Whether the conversation has any stored line yet."""

    def append_chronicle(self, day: int, line: str) -> None:
        """Join one line onto the day's chronicle entry, when it still fits."""


@dataclass(frozen=True)
class MemoryTools:
    """The memory tools for one reply: the store they change and the player the notes are about."""

    store: MemoryStore
    player: str
    # forget is offered only when the player has at least one note to forget.
    has_memories: bool
    # Starts a request in the game: goal id, player name, item, amount and days.
    # None once tracked, else the refusal reason.
    track_debt: Callable[[int, str, ItemId, int, int], Awaitable[str | None]] | None = None
    # The speaker's exact name: hearsay is sourced to it, and a promise, lie, epithet or moment
    # may name only them.
    name: str = ""
    # Sends the small affinity drop for a caught lie; the lie is recorded even when this is None.
    nudge: Callable[[], Awaitable[None]] | None = None
    # The Minecraft day from the mod, or None when it did not say; moments are dated by it.
    day: int | None = None


class OverheardJudge(Protocol):
    async def judge(self, lines: list[str]) -> ReplyAnswer | None:
        """Whether the words are for him, against him or neither. None when no model answered."""
        ...


class GameBridge(Protocol):
    """Sends one action to the game and waits for its final status."""

    async def request(self, action: BackendAction) -> TerminalStatus:
        """Return the terminal status. Raises BridgeUnavailable when no mod is connected."""


@dataclass(frozen=True)
class GameActions:
    """The action tools for one reply: the kinds the model may call, and how to run one."""

    # Only these kinds become tools; a kind not offered is never sent to the mod.
    offered: tuple[ActionKind, ...]
    # Runs one action for the player who spoke. The str is the sound name for play_sound, else None.
    # Never raises: the result is a short sentence the model reads, saying what really happened.
    run: Callable[[ActionKind, str | None], Awaitable[str]]


@dataclass(frozen=True)
class Feeling:
    """A bounded change of how he feels about the player who spoke, with the reason it happened."""

    # Already clamped by the writer; the contract checks the range again on the way out.
    affinity_delta: int
    reason: str


@dataclass(frozen=True)
class WorldLook:
    """The look tools for one reply: the kinds the model may ask for, and how to fetch one fact."""

    # Only these kinds become tools; the fetch answers one need with its masked facts, never raises.
    offered: tuple[QueryKind, ...]
    fetch: Callable[[Need], Awaitable[list[str]]]


@dataclass(frozen=True)
class Reply:
    """What the writer produced: the lines, the feeling, and which model wrote them and how long."""

    # Empty lines mean he chose silence. A canned line has no model, so model stays None.
    lines: list[str]
    # Dev info only: "provider:model" of the model that answered, when a model wrote the lines.
    model: str | None = None
    # Dev info only: how long that model took, in milliseconds.
    latency_ms: int | None = None
    # Set only when the writer found a real reason to feel differently about the player.
    feeling: Feeling | None = None
    # "en" or "pt", as the model named the player's language; None for a canned line.
    language: str | None = None


class LineWriter(Protocol):
    """Turns a built prompt into the lines he speaks."""

    async def write_reply(
        self,
        messages: list[PromptMessage],
        *,
        irritated: bool,
        look: WorldLook | None = None,
        actions: GameActions | None = None,
        memory: MemoryTools | None = None,
    ) -> Reply:
        """Return the reply: 0-8 lines that fit speak, where an empty list means he chose silence.

        With a look, actions or memory, the model may call those tools before it speaks. Never
        raises for provider problems.
        """


@dataclass(frozen=True)
class MeetingRequest:
    """What the meeting writer gets: the built messages, rules first and the request last."""

    messages: list[PromptMessage]


@dataclass(frozen=True)
class MeetingDraft:
    """What the meeting writer wrote: the raw lines, and the request days when the talk asks one."""

    # The raw lines, one per topic; the caller checks them. Empty on any failure.
    lines: list[str]
    # The days the request runs, 1 to 7, as the writer picked them; None means the default rule.
    request_days: int | None = None


class MeetingWriter(Protocol):
    """Writes the whole talk of one meeting in one call, with the main chain."""

    async def write_meeting(self, request: MeetingRequest) -> MeetingDraft:
        """Return the draft of the talk. An empty draft on any failure.

        Never raises for provider problems.
        """


@dataclass(frozen=True)
class MeetingReplyRequest:
    """What the reply writer gets: the built messages, rules first and the player's answer last."""

    messages: list[PromptMessage]


@dataclass(frozen=True)
class MeetingReplyResult:
    """The classified answer and the line he says in reply, which also ends the meeting."""

    # The use case checks it again before it is sent.
    answer: ReplyAnswer
    line: str
    # Only an open talk reads it: he is done, so the floor does not reopen.
    end: bool = False


class MeetingReplyWriter(Protocol):
    """Classifies the player's answer to the closing question and writes his reply, in one call."""

    async def write_reply(self, request: MeetingReplyRequest) -> MeetingReplyResult | None:
        """Return the answer and the line, or None on any failure.

        Never raises for provider problems.
        """


class BookStore(Protocol):
    """Keeps his Black Book: one entry per player, in the world's own file."""

    def book_entries(self) -> list[tuple[str, str]]:
        """Return (player name, text) of the newest entries, oldest first."""

    def save_book_entry(self, player: str, name: str, text: str) -> None:
        """Save the entry of this player, replacing the one he had."""


class DiaryStore(Protocol):
    """Keeps his Emperor's Diary: one entry per game day, in the world's own file."""

    def diary_entries(self) -> list[tuple[int, str]]:
        """Return (day, text) of the newest entries, oldest first."""

    def days_to_write(self, before_day: int, limit: int) -> list[tuple[int, str]]:
        """Return (day, chronicle text) of the oldest days before before_day with no entry yet."""

    def save_diary_entry(self, day: int, text: str) -> None:
        """Save the entry of this day, replacing the one it had."""


class GazetteStore(Protocol):
    """Keeps which days have a Gazette edition, in the world's own file."""

    def gazette_due(self, before_day: int) -> tuple[int, str] | None:
        """Return (day, chronicle text) of the newest day before before_day, when it is newer
        than the last edition. The text is empty when that day only has overheard lines. None on
        a quiet stretch."""

    def overheard(self, day: int) -> list[tuple[str, str]]:
        """Return (player name, line) of what the informant heard that day, oldest first."""

    def save_gazette(self, day: int) -> int:
        """Record the edition of this day and return its number, counted from 1."""

    def active_goals(self) -> list[Goal]:
        """Return the open goals, debts among them."""


class StoryStore(Protocol):
    """Keeps the secret story of the world: written once, in the world's own file."""

    def story_seed(self) -> str | None:
        """Return the story, or None when this world has none yet."""

    def save_story_seed(self, text: str) -> None:
        """Save the story of this world, replacing the one it had."""


class SummaryStore(Protocol):
    """Keeps the rolling summary of each conversation: what he remembers of its older lines."""

    def summary(self, key: str) -> tuple[str, int] | None:
        """Return (text, id of the newest line it covers), or None when there is no summary yet."""

    def save_summary(self, key: str, text: str, upto_id: int) -> None:
        """Replace the summary of this conversation."""

    def lines_outside_window(
        self, key: str, after_id: int, window: int
    ) -> list[tuple[int, ConversationLine]]:
        """Return (id, line) of the lines after after_id outside the newest window, oldest first."""


class WorldStore(
    MemoryStore, BookStore, DiaryStore, GazetteStore, StoryStore, SummaryStore, Protocol
):
    """What one world keeps: his notes, his Black Book, his diary and the rolling summaries."""

    def wipe(self) -> None:
        """Erase this world's chat, notes, summaries, goals, Black Book and diary."""


class BookWriter(Protocol):
    """Writes one entry of the Black Book from a built prompt."""

    @property
    def has_models(self) -> bool: ...

    async def write_entry(self, messages: list[PromptMessage]) -> str | None:
        """Return the raw entry text, or None on any failure. Never raises for provider problems."""


@dataclass(frozen=True)
class GazetteDraft:
    """The text of one edition as the model wrote it, before the limits."""

    front: str
    palace: str
    wanted: str
    # The anonymous source; empty when nothing was overheard.
    source: str = ""


class GazetteWriter(Protocol):
    """Writes one edition of the Gazette from a built prompt."""

    @property
    def has_models(self) -> bool: ...

    async def write_edition(self, messages: list[PromptMessage]) -> GazetteDraft | None:
        """Return the draft, or None on any failure. Never raises for provider problems."""


class SoldierNamer(Protocol):
    """Invents the name of one new soldier from a built prompt."""

    @property
    def has_models(self) -> bool: ...

    async def write_name(self, messages: list[PromptMessage]) -> str | None:
        """Return the raw name, or None on any failure. Never raises for provider problems."""


class DiaryWriter(Protocol):
    """Writes one entry of the Emperor's Diary from a built prompt."""

    @property
    def has_models(self) -> bool: ...

    async def write_entry(self, messages: list[PromptMessage]) -> str | None:
        """Return the raw entry text, or None on any failure. Never raises for provider problems."""


class StoryWriter(Protocol):
    """Writes the secret story of a world from a built prompt."""

    @property
    def has_models(self) -> bool: ...

    async def write_seed(self, messages: list[PromptMessage]) -> str | None:
        """Return the raw story text, or None on any failure. Never raises for provider problems."""


class SummaryWriter(Protocol):
    """Writes one rolling summary from a built prompt."""

    @property
    def has_models(self) -> bool: ...

    async def write_summary(self, messages: list[PromptMessage]) -> str | None:
        """Return the raw summary text, or None on any failure. Never raises for provider issues."""


class BatchWriter(Protocol):
    """Writes one batch of lines for one key: the kind, the phase, the mood and the band."""

    async def write_band_batch(
        self, kind: LineKind, phase: NpcPhase, mood: NpcMood
    ) -> dict[NpcBand, list[str]]:
        """Return the raw candidate lines of every affinity band in one call.

        A band with no lines maps to []; a total failure returns all five as []. Never raises for
        provider problems.
        """

    async def write_batch(
        self,
        kind: LineKind,
        phase: NpcPhase,
        mood: NpcMood,
        band: NpcBand | None = None,
        situation: NpcSituation | None = None,
    ) -> list[str]:
        """Return the raw candidate lines; the caller checks them. [] on any failure.

        Never raises for provider problems.
        """
