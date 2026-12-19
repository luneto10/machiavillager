"""The thread a meeting handler shares with the chat: it reads the thread and adds lines to it."""

from collections.abc import Callable

from machiavillager.application.conversation_store import ConversationStore, player_key
from machiavillager.application.prompt_builder import ConversationLine


class PlayerThread:
    """One player's conversation, found by UUID. Without a store or UUID it is empty."""

    def __init__(self, store: ConversationStore | None, clock: Callable[[], float]) -> None:
        self._store = store
        self._clock = clock

    def recent(self, player_uuid: str | None) -> list[ConversationLine]:
        if self._store is None or player_uuid is None:
            return []
        return self._store.recent(player_key(player_uuid), self._clock())

    def add(self, player_uuid: str | None, *lines: ConversationLine) -> None:
        if self._store is None or player_uuid is None:
            return
        now = self._clock()
        for line in lines:
            self._store.add(player_key(player_uuid), line, now)
