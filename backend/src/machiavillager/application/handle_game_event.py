"""Remembers a game event (hit, death, a request paid or missed) as a system line in the chat."""

import logging
import random
from collections.abc import Callable
from typing import Final

from machiavillager.application.conversation_store import ConversationStore, player_key
from machiavillager.application.gazette_prompt import TRAITOR_LINE
from machiavillager.application.ports import BridgeUnavailable, GameBridge, MemoryStore
from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.domain.debt_rules import item_words
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    GameEventEvent,
    SpeakAction,
    SpeakArgs,
    SuggestRelationshipAction,
    SuggestRelationshipArgs,
)
from machiavillager.domain.protocol.events import GameEventData
from machiavillager.domain.witness_remarks import (
    REMARK_COOLDOWN_SECONDS,
    REMARKED_KINDS,
    witness_remark,
)

logger = logging.getLogger(__name__)

# The sentence the backend writes for each kind; the mod sends only the kind, never text.
EVENT_TEXT: Final = {
    "traitor_exposed": "You declared {name} a traitor.",
    "hit": "{name} hit you.",
    "player_died": "{name} died.",
    "killed_him": "{name} killed you. You came back, and you remember who did it.",
    "gave_gift": "{name} gave you a pumpkin pie.",
    "took_scepter": (
        "{name} took the Scepter and rules the empire in your place. "
        "You are a rebel now, and you plot your return."
    ),
    "lost_scepter": "{name} lost the Scepter. The empire is yours to take back.",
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
    "traitor_exposed": TRAITOR_LINE,
    "player_died": "{name} died.",
    "killed_him": "{name} killed you.",
    "took_scepter": "{name} took the Scepter from him.",
    "lost_scepter": "{name} lost the Scepter.",
    # What he saw with his own eyes is the history worth telling; a few broken blocks are not.
    "villager_killed": "{name} killed a villager in front of him.",
    "iron_golem_killed": "{name} killed an iron golem in front of him.",
}
CHRONICLE_PAID_OFF: Final = "{name} paid off {amount} {words}."
CHRONICLE_OVERDUE: Final = "{name} never delivered {remaining} {words}."
# What he saw, in the player's thread; the count is how many blocks in one window.
WITNESSED_TEXT: Final = {
    "villager_killed": "You saw {name} kill a villager.",
    "iron_golem_killed": "You saw {name} kill an iron golem.",
    "blocks_broken": "You saw {name} break {count} blocks near you.",
}
# The affinity change for what he saw, by kind, and the reason sent to the mod.
BLOCKS_TRUST_FLOOR: Final = 20
WITNESS_FEELINGS: Final = {
    "villager_killed": (-8, "killed a villager he saw"),
    "iron_golem_killed": (-6, "killed an iron golem he saw"),
    "blocks_broken": (-2, "broke blocks close to him"),
    # A coup is personal: he does not forgive a hand on his throne.
    "took_scepter": (-10, "took the Scepter from him"),
}
# The mod answers a suggestion at once, so a short wait keeps a silent mod from delaying the rest.
SUGGESTION_TIMEOUT_MS: Final = 5_000
# A remark is one line, so it needs far less than a chat reply's time.
REMARK_TIMEOUT_MS: Final = 15_000


def _event_text(data: GameEventData, paid_total: int) -> str:
    """The sentence the player's thread keeps for this event, written by the backend."""

    name = data.player_name
    if data.kind == "paid_debt":
        words = item_words(data.item)
        # Paid in full: the whole request is named, not just the last part of it.
        if data.remaining == 0:
            return PAID_OFF_TEXT.format(name=name, amount=paid_total, words=words)
        return PAID_TEXT.format(
            name=name, amount=data.amount, remaining=data.remaining, words=words
        )
    if data.kind == "debt_overdue":
        return OVERDUE_TEXT.format(name=name, remaining=data.remaining, words=item_words(data.item))
    if data.kind in WITNESSED_TEXT:
        return WITNESSED_TEXT[data.kind].format(name=name, count=data.count)
    return EVENT_TEXT[data.kind].format(name=name)


def _chronicle_line(data: GameEventData, paid_total: int) -> str | None:
    """The chronicle line for this event, or None when the event is not history."""

    name = data.player_name
    if data.kind == "paid_debt":
        # Only the settling payment is history; a partial one is still in the request.
        if data.remaining != 0:
            return None
        return CHRONICLE_PAID_OFF.format(name=name, amount=paid_total, words=item_words(data.item))
    if data.kind == "debt_overdue":
        return CHRONICLE_OVERDUE.format(
            name=name, remaining=data.remaining, words=item_words(data.item)
        )
    text = CHRONICLE_TEXT.get(data.kind)
    return None if text is None else text.format(name=name)


def _witness_feeling(data: GameEventData) -> tuple[int, str] | None:
    """The affinity change this event causes, or None: few blocks broken count for nothing."""

    if data.kind not in WITNESS_FEELINGS:
        return None
    if data.kind == "blocks_broken" and (data.count or 0) < BLOCKS_TRUST_FLOOR:
        return None
    return WITNESS_FEELINGS[data.kind]


class HandleGameEvent:
    """Adds what happened in the game to the player's thread, so he remembers it."""

    def __init__(
        self,
        store: ConversationStore,
        clock: Callable[[], float],
        *,
        on_activity: Callable[[str, str, str | None], None] | None = None,
        memories: MemoryStore | None = None,
        bridge: GameBridge | None = None,
        new_request_id: Callable[[], str] | None = None,
        language: Callable[[], str] | None = None,
        pick: Callable[[], int] = lambda: random.randrange(1_000),
    ) -> None:
        self._store = store
        self._clock = clock
        # Told after each event is kept, so the Black Book can count it; an event has no phase.
        self._on_activity = on_activity
        # Where the request's paid amount and status are kept; None turns the bookkeeping off.
        self._memories = memories
        # Sends what he saw as a feeling change; None keeps the thread-only tests as they are.
        self._bridge = bridge
        self._new_request_id = new_request_id
        # The world's language, read at call time; without it he does not remark on a kill.
        self._language = language
        self._pick = pick
        self._last_remark: dict[str, float] = {}

    async def __call__(self, event: GameEventEvent) -> None:
        data = event.data
        name = data.player_name
        paid_total = self._settle_debt(data)
        text = _event_text(data, paid_total) + self._follow_through(data)
        line = ConversationLine(speaker=name, text=text, from_npc=False, system=True)
        self._store.add(player_key(data.player_uuid), line, self._clock())
        self._keep_history(data, paid_total)

        if self._on_activity is not None:
            self._on_activity(str(data.player_uuid), name, None)

        await self._feel(event)
        await self._remark(event)

    async def _feel(self, event: GameEventEvent) -> None:
        """Sends the affinity change for what he saw. Never raises: the line is kept already."""

        feeling = _witness_feeling(event.data)
        if feeling is None or self._bridge is None or self._new_request_id is None:
            return
        delta, reason = feeling
        action = SuggestRelationshipAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=self._new_request_id(),
            action="suggest_relationship",
            args=SuggestRelationshipArgs(
                player=event.data.player_uuid, affinity_delta=delta, reason=reason
            ),
            timeout_ms=SUGGESTION_TIMEOUT_MS,
            in_reply_to=event.event_id,
        )
        try:
            status = await self._bridge.request(action)
        except BridgeUnavailable:
            logger.info("witness feeling %s not sent: no mod is connected", action.request_id)
            return
        except Exception as error:
            logger.warning("witness feeling %s failed: %s", action.request_id, type(error).__name__)
            return
        logger.info("witness feeling %s finished: %s", action.request_id, status.status)

    async def _remark(self, event: GameEventEvent) -> None:
        """Say a line out loud about a kill he saw, once per cooldown. Never raises."""

        data = event.data
        if data.kind not in REMARKED_KINDS or self._bridge is None:
            return
        if self._language is None or self._new_request_id is None:
            return
        player = str(data.player_uuid)
        now = self._clock()
        last = self._last_remark.get(player)
        if last is not None and now - last < REMARK_COOLDOWN_SECONDS:
            return
        line = witness_remark(data.kind, data.player_name, self._language(), self._pick())
        if line is None:
            return
        self._last_remark[player] = now
        action = SpeakAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=self._new_request_id(),
            action="speak",
            args=SpeakArgs(lines=[line]),
            timeout_ms=REMARK_TIMEOUT_MS,
            in_reply_to=event.event_id,
        )
        try:
            await self._bridge.request(action)
        except BridgeUnavailable:
            logger.info("witness remark %s not sent: no mod is connected", action.request_id)
        except Exception as error:
            logger.warning("witness remark %s failed: %s", action.request_id, type(error).__name__)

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
            return self._memories.pay_debt(data.goal_id, data.amount, status, data.remaining)
        return self._memories.pay_debt(data.goal_id, 0, "failed", data.remaining)
