"""Holds the notes and Black Book of the world that is open now, so no handler needs a new one."""

from typing import Final

from machiavillager.application.ports import (
    Epithet,
    Goal,
    GoalSet,
    Hearsay,
    Memory,
    Moment,
    Promise,
    WorldStore,
)
from machiavillager.application.prompt_builder import ConversationLine

# Read by the model when no world is open, so it knows a note could not be kept.
NO_WORLD: Final = "refused: no memory right now"


class WorldSession:
    """Notes and Black Book that delegate to the attached world, and say no when none is open."""

    def __init__(self) -> None:
        self._store: WorldStore | None = None
        # Meetings carry no game day, so a request made in one dates itself from the last chat.
        self._last_day: int | None = None

    def attach(self, store: WorldStore | None) -> None:
        """Set the store of the world that just opened, or None when the world closed."""

        self._store = store
        # The day the world was last at, kept in its file so a restart does not forget it.
        self._last_day = None if store is None else store.last_day()

    def hearsay(self, about: str) -> list[Hearsay]:
        return [] if self._store is None else self._store.hearsay(about)

    def active_promises(self, player: str) -> list[Promise]:
        return [] if self._store is None else self._store.active_promises(player)

    def keep_promises(self, goal_id: int) -> list[Promise]:
        return [] if self._store is None else self._store.keep_promises(goal_id)

    # Above list(): once that method exists, the name list in an annotation means the method.
    def book_entries(self) -> list[tuple[str, str]]:
        return [] if self._store is None else self._store.book_entries()

    def save_book_entry(self, player: str, name: str, text: str) -> None:
        if self._store is not None:
            self._store.save_book_entry(player, name, text)

    def diary_entries(self) -> list[tuple[int, str]]:
        return [] if self._store is None else self._store.diary_entries()

    def days_to_write(self, before_day: int, limit: int) -> list[tuple[int, str]]:
        return [] if self._store is None else self._store.days_to_write(before_day, limit)

    def save_diary_entry(self, day: int, text: str) -> None:
        if self._store is not None:
            self._store.save_diary_entry(day, text)

    def gazette_due(self, before_day: int) -> tuple[int, str] | None:
        return None if self._store is None else self._store.gazette_due(before_day)

    def overhear(self, day: int, name: str, line: str) -> None:
        if self._store is not None:
            self._store.overhear(day, name, line)

    def overheard(self, day: int) -> list[tuple[str, str]]:
        return [] if self._store is None else self._store.overheard(day)

    def save_gazette(self, day: int) -> int:
        return 0 if self._store is None else self._store.save_gazette(day)

    def summary(self, key: str) -> tuple[str, int] | None:
        return None if self._store is None else self._store.summary(key)

    def save_summary(self, key: str, text: str, upto_id: int) -> None:
        if self._store is not None:
            self._store.save_summary(key, text, upto_id)

    def story_seed(self) -> str | None:
        return None if self._store is None else self._store.story_seed()

    def save_story_seed(self, text: str) -> None:
        if self._store is not None:
            self._store.save_story_seed(text)

    def lines_outside_window(
        self, key: str, after_id: int, window: int
    ) -> list[tuple[int, ConversationLine]]:
        return (
            [] if self._store is None else self._store.lines_outside_window(key, after_id, window)
        )

    def wipe(self) -> None:
        if self._store is not None:
            self._store.wipe()

    # Above list(): once that method exists, the name list in an annotation means the method.
    def moments(self, player: str) -> list[Moment]:
        return [] if self._store is None else self._store.moments(player)

    def chronicle_recent(self, limit: int) -> list[tuple[int, str]]:
        return [] if self._store is None else self._store.chronicle_recent(limit)

    # Above list(): once that method exists, the name list in an annotation means the method.
    def request_history(self, player_name: str) -> list[tuple[str, int, int, str]]:
        return [] if self._store is None else self._store.request_history(player_name)

    # Above list(): once that method exists, the name list in an annotation means the method.
    def active_goals(self) -> list[Goal]:
        return [] if self._store is None else self._store.active_goals()

    def list(self, player: str) -> list[Memory]:
        return [] if self._store is None else self._store.list(player)

    def remember(
        self,
        player: str,
        key: str,
        text: str,
        about: str | None = None,
        source: str | None = None,
    ) -> str:
        if self._store is None:
            return NO_WORLD
        return self._store.remember(player, key, text, about=about, source=source)

    def call_out_lie(self, player: str, claim: str, fact: str) -> str:
        return NO_WORLD if self._store is None else self._store.call_out_lie(player, claim, fact)

    def caught_lies(self, player: str) -> int:
        return 0 if self._store is None else self._store.caught_lies(player)

    def make_promise(
        self, player: str, name: str, kind: str, text: str, goal_id: int | None
    ) -> str:
        if self._store is None:
            return NO_WORLD
        return self._store.make_promise(player, name, kind, text, goal_id)

    def forget(self, player: str, key: str) -> str:
        return NO_WORLD if self._store is None else self._store.forget(player, key)

    def set_goal(
        self, text: str, player: str | None, item: str | None, amount: int | None
    ) -> GoalSet:
        if self._store is None:
            return GoalSet(NO_WORLD, None)
        return self._store.set_goal(text, player, item, amount)

    def discard_goal(self, goal_id: int) -> None:
        if self._store is not None:
            self._store.discard_goal(goal_id)

    def note_day(self, day: int) -> None:
        self._last_day = day
        if self._store is not None:
            self._store.note_day(day)

    def last_day(self) -> int | None:
        return self._last_day

    def set_due_day(self, goal_id: int, day: int) -> None:
        if self._store is not None:
            self._store.set_due_day(goal_id, day)

    def pay_debt(self, goal_id: int, amount: int, status: str, remaining: int | None = None) -> int:
        if self._store is None:
            return 0
        return self._store.pay_debt(goal_id, amount, status, remaining)

    def epithet(self, player: str) -> Epithet | None:
        return None if self._store is None else self._store.epithet(player)

    def set_epithet(self, player: str, text: str, day: int | None) -> str:
        return NO_WORLD if self._store is None else self._store.set_epithet(player, text, day)

    def mark_moment(self, player: str, text: str, day: int | None) -> str:
        return NO_WORLD if self._store is None else self._store.mark_moment(player, text, day)

    def forget_moment(self, player: str, moment_id: int) -> str:
        return NO_WORLD if self._store is None else self._store.forget_moment(player, moment_id)

    def has_lines(self, key: str) -> bool:
        return False if self._store is None else self._store.has_lines(key)

    def append_chronicle(self, day: int, line: str) -> None:
        if self._store is not None:
            self._store.append_chronicle(day, line)
