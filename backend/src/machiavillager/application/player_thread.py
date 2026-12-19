"""The thread a meeting handler shares with the chat: it reads the thread and adds lines to it."""

from collections.abc import Callable

from machiavillager.application.conversation_store import ConversationStore, player_key
from machiavillager.application.ports import SummaryStore
from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.application.rolling_summary import RollingSummary


class PlayerThread:
    """One player's conversation, found by UUID. Without a store or UUID it is empty and silent."""

    def __init__(
        self,
        store: ConversationStore | None,
        clock: Callable[[], float],
        summaries: SummaryStore | None = None,
        rolling: RollingSummary | None = None,
    ) -> None:
        self._store = store
        self._clock = clock
        # Holds his summary of the talk that slid out of the window.
        self._summaries = summaries
        # Writes that summary in the background once enough older lines have built up.
        self._rolling = rolling

    def recent(self, player_uuid: str | None) -> list[ConversationLine]:
        if self._store is None or player_uuid is None:
            return []
        return self._store.recent(player_key(player_uuid), self._clock())

    def summary(self, player_uuid: str | None) -> str | None:
        if self._summaries is None or player_uuid is None:
            return None
        saved = self._summaries.summary(player_key(player_uuid))
        return None if saved is None else saved[0]

    def add(self, player_uuid: str | None, name: str, *lines: ConversationLine) -> None:
        if self._store is None or player_uuid is None:
            return
        key = player_key(player_uuid)
        now = self._clock()
        for line in lines:
            self._store.add(key, line, now)
        if self._rolling is not None:
            self._rolling.note(key, name)
