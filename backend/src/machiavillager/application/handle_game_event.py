"""Remembers a game event (a hit, a death) as a system line in the player's chat window."""

from collections.abc import Callable
from typing import Final

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.domain.protocol import GameEventEvent

# The sentence the backend writes for each kind; the mod sends only the kind, never text.
EVENT_TEXT: Final = {
    "hit": "{name} hit you.",
    "player_died": "{name} died.",
    "killed_him": "{name} killed you. You came back, and you remember who did it.",
    "gave_gift": "{name} gave you a pumpkin pie.",
}


class HandleGameEvent:
    """Adds what happened in the game to the player's thread, so he remembers it."""

    def __init__(self, store: ConversationStore, clock: Callable[[], float]) -> None:
        self._store = store
        self._clock = clock

    async def __call__(self, event: GameEventEvent) -> None:
        name = event.data.player_name
        text = EVENT_TEXT[event.data.kind].format(name=name)
        line = ConversationLine(speaker=name, text=text, from_npc=False, system=True)
        self._store.add(f"player:{event.data.player_uuid}", line, self._clock())
