"""Holds the notes and Black Book of the world that is open now, so no handler needs a new one."""

from typing import Final

from machiavillager.application.ports import Memory, WorldStore

# Read by the model when no world is open, so it knows a note could not be kept.
NO_WORLD: Final = "refused: no memory right now"


class WorldSession:
    """Notes and Black Book that delegate to the attached world, and say no when none is open."""

    def __init__(self) -> None:
        self._store: WorldStore | None = None

    def attach(self, store: WorldStore | None) -> None:
        """Set the store of the world that just opened, or None when the world closed."""

        self._store = store

    # Above list(): once that method exists, the name list in an annotation means the method.
    def book_entries(self) -> list[tuple[str, str]]:
        return [] if self._store is None else self._store.book_entries()

    def save_book_entry(self, player: str, name: str, text: str) -> None:
        if self._store is not None:
            self._store.save_book_entry(player, name, text)

    def list(self, player: str) -> list[Memory]:
        return [] if self._store is None else self._store.list(player)

    def remember(self, player: str, key: str, text: str) -> str:
        return NO_WORLD if self._store is None else self._store.remember(player, key, text)

    def forget(self, player: str, key: str) -> str:
        return NO_WORLD if self._store is None else self._store.forget(player, key)
