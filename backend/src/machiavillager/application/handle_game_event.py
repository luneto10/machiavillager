"""Remembers a game event (a hit, a death, a debt) as a system line in the player's chat window."""

from collections.abc import Callable
from typing import Final

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.ports import MemoryStore
from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.domain.protocol import GameEventEvent
from machiavillager.domain.protocol.events import GameEventData

# The sentence the backend writes for each kind; the mod sends only the kind, never text.
EVENT_TEXT: Final = {
    "hit": "{name} hit you.",
    "player_died": "{name} died.",
    "killed_him": "{name} killed you. You came back, and you remember who did it.",
    "gave_gift": "{name} gave you a pumpkin pie.",
}
PAID_TEXT: Final = "{name} paid you {amount} emeralds; {remaining} still owed."
PAID_OFF_TEXT: Final = "{name} paid off the whole debt ({amount} emeralds)."
OVERDUE_TEXT: Final = "{name} let the debt run out: {remaining} emeralds never paid."


def _event_text(data: GameEventData) -> str:
    """The sentence the player's thread keeps for this event, written by the backend."""

    name = data.player_name
    if data.kind == "paid_debt":
        if data.remaining == 0:
            return PAID_OFF_TEXT.format(name=name, amount=data.amount)
        return PAID_TEXT.format(name=name, amount=data.amount, remaining=data.remaining)
    if data.kind == "debt_overdue":
        return OVERDUE_TEXT.format(name=name, remaining=data.remaining)
    return EVENT_TEXT[data.kind].format(name=name)


class HandleGameEvent:
    """Adds what happened in the game to the player's thread, so he remembers it."""

    def __init__(
        self,
        store: ConversationStore,
        clock: Callable[[], float],
        *,
        on_activity: Callable[[str, str, str | None], None] | None = None,
        memories: MemoryStore | None = None,
    ) -> None:
        self._store = store
        self._clock = clock
        # Told after each event is kept, so the Black Book can count it; an event has no phase.
        self._on_activity = on_activity
        # Where the debt's paid amount and status are kept; None turns the debt bookkeeping off.
        self._memories = memories

    async def __call__(self, event: GameEventEvent) -> None:
        data = event.data
        name = data.player_name
        line = ConversationLine(speaker=name, text=_event_text(data), from_npc=False, system=True)
        self._store.add(f"player:{data.player_uuid}", line, self._clock())

        self._settle_debt(data)
        if self._on_activity is not None:
            self._on_activity(str(data.player_uuid), name, None)

    def _settle_debt(self, data: GameEventData) -> None:
        """Keep a payment or a missed deadline in the debt goal; a paid-off debt is completed."""

        if self._memories is None:
            return
        if data.kind == "paid_debt":
            status = "completed" if data.remaining == 0 else "active"
            self._memories.pay_debt(data.goal_id, data.amount, status)
        elif data.kind == "debt_overdue":
            self._memories.pay_debt(data.goal_id, 0, "failed")
