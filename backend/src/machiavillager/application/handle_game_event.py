"""Remembers a game event (hit, death, a request paid or missed) as a system line in the chat."""

from collections.abc import Callable
from typing import Final

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.ports import MemoryStore
from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.domain.debt_rules import ITEM_WORDS
from machiavillager.domain.protocol import GameEventEvent
from machiavillager.domain.protocol.events import GameEventData

# The sentence the backend writes for each kind; the mod sends only the kind, never text.
EVENT_TEXT: Final = {
    "hit": "{name} hit you.",
    "player_died": "{name} died.",
    "killed_him": "{name} killed you. You came back, and you remember who did it.",
    "gave_gift": "{name} gave you a pumpkin pie.",
}
PAID_TEXT: Final = "{name} gave you {amount} {words}; {remaining} still owed."
PAID_OFF_TEXT: Final = "{name} delivered all {amount} {words}."
OVERDUE_TEXT: Final = "{name} let the deadline pass: {remaining} {words} never delivered."
# Added to the event line when a request he made a promise or threat about closes, so he follows
# through in words, as the one who said it.
FOLLOW_THROUGH: Final = {
    "promise": ' You promised them: "{text}". Say you keep your word.',
    "threat": ' You warned them: "{text}". Say you warned them, and what comes now.',
}
# The chronicle keeps only history: a settled or lapsed debt, and a death. Hits and gifts are not.
CHRONICLE_TEXT: Final = {
    "player_died": "{name} died.",
    "killed_him": "{name} killed you.",
}
CHRONICLE_PAID_OFF: Final = "{name} paid off {amount} {words}."
CHRONICLE_OVERDUE: Final = "{name} never delivered {remaining} {words}."


def _event_text(data: GameEventData, paid_total: int) -> str:
    """The sentence the player's thread keeps for this event, written by the backend."""

    name = data.player_name
    if data.kind == "paid_debt":
        words = ITEM_WORDS[data.item]
        # Paid in full: the whole request is named, not just the last part of it.
        if data.remaining == 0:
            return PAID_OFF_TEXT.format(name=name, amount=paid_total, words=words)
        return PAID_TEXT.format(
            name=name, amount=data.amount, remaining=data.remaining, words=words
        )
    if data.kind == "debt_overdue":
        return OVERDUE_TEXT.format(name=name, remaining=data.remaining, words=ITEM_WORDS[data.item])
    return EVENT_TEXT[data.kind].format(name=name)


def _chronicle_line(data: GameEventData, paid_total: int) -> str | None:
    """The chronicle line for this event, or None when the event is not history."""

    name = data.player_name
    if data.kind == "paid_debt":
        # Only the settling payment is history; a partial one is still in the request.
        if data.remaining != 0:
            return None
        return CHRONICLE_PAID_OFF.format(name=name, amount=paid_total, words=ITEM_WORDS[data.item])
    if data.kind == "debt_overdue":
        return CHRONICLE_OVERDUE.format(
            name=name, remaining=data.remaining, words=ITEM_WORDS[data.item]
        )
    text = CHRONICLE_TEXT.get(data.kind)
    return None if text is None else text.format(name=name)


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
        # Where the request's paid amount and status are kept; None turns the bookkeeping off.
        self._memories = memories

    async def __call__(self, event: GameEventEvent) -> None:
        data = event.data
        name = data.player_name
        paid_total = self._settle_debt(data)
        text = _event_text(data, paid_total) + self._follow_through(data)
        line = ConversationLine(speaker=name, text=text, from_npc=False, system=True)
        self._store.add(f"player:{data.player_uuid}", line, self._clock())
        self._keep_history(data, paid_total)

        if self._on_activity is not None:
            self._on_activity(str(data.player_uuid), name, None)

    def _follow_through(self, data: GameEventData) -> str:
        """The promises and threats tied to a request that just closed, kept now; "" otherwise."""

        closed = (data.kind == "paid_debt" and data.remaining == 0) or data.kind == "debt_overdue"
        if self._memories is None or data.goal_id is None or not closed:
            return ""
        promises = self._memories.keep_promises(data.goal_id)
        return "".join(
            FOLLOW_THROUGH[promise.kind].format(text=promise.text) for promise in promises
        )

    def _keep_history(self, data: GameEventData, paid_total: int) -> None:
        """Add the event to the game day's chronicle, when it is history and a day is known."""

        if self._memories is None:
            return
        line = _chronicle_line(data, paid_total)
        if line is None:
            return
        # Game events carry no day, so the chronicle dates them by the last day the mod reported.
        day = self._memories.last_day()
        if day is None:
            return
        self._memories.append_chronicle(day, line)

    def _settle_debt(self, data: GameEventData) -> int:
        """Keep a payment or a missed deadline in the request; return the total paid so far."""

        if data.kind not in ("paid_debt", "debt_overdue") or data.goal_id is None:
            return 0
        if self._memories is None:
            return data.amount or 0
        if data.kind == "paid_debt":
            status = "completed" if data.remaining == 0 else "active"
            return self._memories.pay_debt(data.goal_id, data.amount, status)
        return self._memories.pay_debt(data.goal_id, 0, "failed")
