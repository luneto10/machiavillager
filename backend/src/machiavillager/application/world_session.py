"""Holds the notes and Black Book of the world that is open now, so no handler needs a new one."""

from typing import Final

from machiavillager.application.ports import Goal, GoalSet, Memory, WorldStore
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
        self._last_day = None

    # Above list(): once that method exists, the name list in an annotation means the method.
    def book_entries(self) -> list[tuple[str, str]]:
        return [] if self._store is None else self._store.book_entries()

    def save_book_entry(self, player: str, name: str, text: str) -> None:
        if self._store is not None:
            self._store.save_book_entry(player, name, text)

    def summary(self, key: str) -> tuple[str, int] | None:
        return None if self._store is None else self._store.summary(key)

    def save_summary(self, key: str, text: str, upto_id: int) -> None:
        if self._store is not None:
            self._store.save_summary(key, text, upto_id)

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
    def active_goals(self) -> list[Goal]:
        return [] if self._store is None else self._store.active_goals()

    def list(self, player: str) -> list[Memory]:
        return [] if self._store is None else self._store.list(player)

    def remember(self, player: str, key: str, text: str) -> str:
        return NO_WORLD if self._store is None else self._store.remember(player, key, text)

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

    def last_day(self) -> int | None:
        return self._last_day

    def set_due_day(self, goal_id: int, day: int) -> None:
        if self._store is not None:
            self._store.set_due_day(goal_id, day)

    def pay_debt(self, goal_id: int, amount: int, status: str) -> int:
        return 0 if self._store is None else self._store.pay_debt(goal_id, amount, status)
