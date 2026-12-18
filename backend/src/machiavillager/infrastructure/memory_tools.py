"""The memory tools the model may call: remember a lasting fact about a player, forget one, and
ask a player for an item for his plans."""

import logging
from collections.abc import Awaitable, Callable
from typing import Final

from pydantic_ai.toolsets import FunctionToolset

from machiavillager.application.ports import MemoryStore
from machiavillager.domain.debt_rules import request_days
from machiavillager.domain.protocol.common import DebtItem

logger = logging.getLogger(__name__)

# What the model reads when the game does not take a request: nothing is asked, the goal is gone.
DEBT_NOT_TRACKED: Final = (
    "refused: the game did not record the request (no such player online or known)"
)

REMEMBER_DESCRIPTION: Final = (
    "Note a lasting fact about the player you are talking to, under a short key: a name they "
    "prefer, a like, a dislike, a promise, a grudge. Same key replaces the old note."
)
FORGET_DESCRIPTION: Final = (
    "Delete the note with this key. Call it when the player says it is wrong."
)
SET_GOAL_DESCRIPTION: Final = (
    "Ask a player for something for your plans: bread for the bakery, iron for your guards, "
    "emeralds you are owed. Give the player's exact username (never a nickname you call them), "
    "the item and the amount; the game then keeps "
    "the request and reminds you of what is still owed. Pick days from how you feel about the "
    "player: a despised player gets one day, a friend more. Ask only when the conversation gives "
    "you a real reason. You can only ask for emeralds, bread, wheat, iron ingots, gold ingots, "
    "coal, diamonds or cooked beef; if a player offers anything else, say in character which of "
    "these you would take instead."
)


SET_EPITHET_DESCRIPTION: Final = (
    "Give the player a short name of 2 to 5 words that sticks, such as 'the Bread Thief', from "
    "what they DID in the events you remember, never because they asked you for it. The player "
    "is the exact username you are talking to. Replaces the name you had for them."
)
MARK_MOMENT_DESCRIPTION: Final = (
    "Keep a defining moment with the player you are talking to: one sentence, up to 160 "
    "characters, of something that really happened and what it means, with the day. You keep at "
    "most 6; when full, forget the weakest with forget_moment first."
)
FORGET_MOMENT_DESCRIPTION: Final = "Let go of one of your kept moments by its id."
# Said when a story tool names someone other than the player he is talking to.
NOT_SPEAKER: Final = "refused: you can only name the player you are talking to"


def _remember_tool(store: MemoryStore, player: str) -> Callable[[str, str], str]:
    def remember(key: str, text: str) -> str:
        result = store.remember(player, key, text)
        logger.info("memory remember ok=%s", not result.startswith("refused"))
        return result

    return remember


def _forget_tool(store: MemoryStore, player: str) -> Callable[[str], str]:
    def forget(key: str) -> str:
        result = store.forget(player, key)
        logger.info("memory forget ok=%s", not result.startswith("refused"))
        return result

    return forget


def _set_goal_tool(
    store: MemoryStore,
    track_debt: Callable[[int, str, DebtItem, int, int], Awaitable[bool]] | None,
) -> Callable[..., Awaitable[str]]:
    async def set_goal(
        text: str,
        player: str | None = None,
        item: DebtItem | None = None,
        amount: int | None = None,
        days: int | None = None,
    ) -> str:
        made = store.set_goal(text, player, item, amount)
        logger.info("goal set ok=%s", made.goal_id is not None)
        if made.goal_id is None or player is None or item is None or amount is None:
            return made.result
        # The request waits for the game to take it; a request the game refuses is dropped.
        if track_debt is not None and await track_debt(
            made.goal_id, player, item, amount, request_days(amount, days)
        ):
            return made.result
        store.discard_goal(made.goal_id)
        return DEBT_NOT_TRACKED

    return set_goal


def _set_epithet_tool(
    store: MemoryStore, speaker: str, day: int | None
) -> Callable[[str, str], str]:
    def set_epithet(player: str, epithet: str) -> str:
        if player != speaker:
            return NOT_SPEAKER
        return store.set_epithet(player, epithet, day)

    return set_epithet


def _mark_moment_tool(
    store: MemoryStore, speaker: str, day: int | None
) -> Callable[[str, str], str]:
    def mark_moment(player: str, text: str) -> str:
        if player != speaker:
            return NOT_SPEAKER
        return store.mark_moment(player, text, day)

    return mark_moment


def _forget_moment_tool(store: MemoryStore, speaker: str) -> Callable[[int], str]:
    def forget_moment(moment_id: int) -> str:
        return store.forget_moment(speaker, moment_id)

    return forget_moment


def memory_toolset(
    store: MemoryStore,
    player: str,
    has_memories: bool,
    track_debt: Callable[[int, str, DebtItem, int, int], Awaitable[bool]] | None = None,
    *,
    speaker: str | None = None,
    day: int | None = None,
) -> FunctionToolset:
    """A toolset with remember and set_goal; forget once there is a note to forget.

    The story tools (set_epithet, mark_moment, forget_moment) come with the speaker's name, which
    is the only player they may name; without it they are not offered.
    """

    toolset = FunctionToolset()
    toolset.add_function(_remember_tool(store, player), description=REMEMBER_DESCRIPTION)
    toolset.add_function(_set_goal_tool(store, track_debt), description=SET_GOAL_DESCRIPTION)
    if has_memories:
        toolset.add_function(_forget_tool(store, player), description=FORGET_DESCRIPTION)
    if speaker is not None:
        toolset.add_function(
            _set_epithet_tool(store, speaker, day), description=SET_EPITHET_DESCRIPTION
        )
        toolset.add_function(
            _mark_moment_tool(store, speaker, day), description=MARK_MOMENT_DESCRIPTION
        )
        toolset.add_function(
            _forget_moment_tool(store, speaker), description=FORGET_MOMENT_DESCRIPTION
        )
    return toolset
