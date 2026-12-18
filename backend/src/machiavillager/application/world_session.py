"""Holds the memory store of the world that is open now, so the handler never needs a new one."""

from typing import Final

from machiavillager.application.ports import Memory, MemoryStore

# Read by the model when no world is open, so it knows a note could not be kept.
NO_WORLD: Final = "refused: no memory right now"


class WorldSession:
    """A MemoryStore that delegates to the attached world, and says no when none is attached."""

    def __init__(self) -> None:
        self._store: MemoryStore | None = None

    def attach(self, store: MemoryStore | None) -> None:
        """Set the store of the world that just opened, or None when the world closed."""

        self._store = store

    def list(self, player: str) -> list[Memory]:
        return [] if self._store is None else self._store.list(player)

    def remember(self, player: str, key: str, text: str) -> str:
        return NO_WORLD if self._store is None else self._store.remember(player, key, text)

    def forget(self, player: str, key: str) -> str:
        return NO_WORLD if self._store is None else self._store.forget(player, key)
