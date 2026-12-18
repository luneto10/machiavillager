"""The memory tools the model may call: remember a lasting fact about a player, forget one, and
ask a player for an item for his plans."""

import logging
from collections.abc import Awaitable, Callable
from typing import Final

from pydantic_ai.toolsets import FunctionToolset

from machiavillager.application.ports import MemoryStore
from machiavillager.domain.debt_rules import item_id, request_days

logger = logging.getLogger(__name__)

# What the model reads when the game refuses a request: the reason in words it can act on.
BASIC_EXAMPLES: Final = "bread, wheat, coal, iron_ingot or cooked_beef"
REFUSALS: Final[dict[str, str]] = {
    "unknown_item": f"that item is not in the game; ask for basics such as {BASIC_EXAMPLES}",
    "forbidden_item": f"that item can never be a request; ask for basics such as {BASIC_EXAMPLES}",
    "item_not_in_phase": (
        f"that item is not allowed at this stage; ask for basics such as {BASIC_EXAMPLES}"
    ),
    "amount_over_budget": "that many is more than you may ask for of that item; ask for fewer",
    "unknown_player": "that player is not online",
}
DEFAULT_REFUSAL: Final = "the game could not take the request"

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
    "an item that fits your plans as a Minecraft item id such as minecraft:bread (a bare name "
    "like bread works too), and the amount; the game then keeps the request and reminds you of "
    "what is still owed. Your phase limits what you may ask for: basics at any stage (bread, "
    "wheat, carrot, potato, apple, cooked_beef, coal, iron_ingot, copper_ingot, oak_log, "
    "cobblestone, wool), then gold_ingot, emerald, diamond, redstone and iron tools, then "
    "potions, ender_pearl, golden_apple and diamond gear, then netherite_ingot, blaze_rod and "
    "ghast_tear. A refusal says what is not allowed. Pick days from how you feel about the "
    "player: a despised player gets one day, a friend more. Ask only when the conversation "
    "gives you a real reason."
)


def refusal_text(reason: str) -> str:
    """What the model reads when the game refused a request, and why."""

    return f"refused: {REFUSALS.get(reason, DEFAULT_REFUSAL)}"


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
    track_debt: Callable[[int, str, str, int, int], Awaitable[str | None]] | None,
) -> Callable[..., Awaitable[str]]:
    async def set_goal(
        text: str,
        player: str | None = None,
        item: str | None = None,
        amount: int | None = None,
        days: int | None = None,
    ) -> str:
        made = store.set_goal(text, player, None if item is None else item_id(item), amount)
        logger.info("goal set ok=%s", made.goal_id is not None)
        if made.goal_id is None or player is None or item is None or amount is None:
            return made.result
        # The request waits for the game to take it; a request the game refuses is dropped, and the
        # model is told the reason so it can ask for something else in character.
        refusal = (
            "unavailable"
            if track_debt is None
            else await track_debt(
                made.goal_id, player, item_id(item), amount, request_days(amount, days)
            )
        )
        if refusal is None:
            return made.result
        store.discard_goal(made.goal_id)
        return refusal_text(refusal)

    return set_goal


def memory_toolset(
    store: MemoryStore,
    player: str,
    has_memories: bool,
    track_debt: Callable[[int, str, str, int, int], Awaitable[str | None]] | None = None,
) -> FunctionToolset:
    """A toolset with remember and set_goal; forget once there is a note to forget."""

    toolset = FunctionToolset()
    toolset.add_function(_remember_tool(store, player), description=REMEMBER_DESCRIPTION)
    toolset.add_function(_set_goal_tool(store, track_debt), description=SET_GOAL_DESCRIPTION)
    if has_memories:
        toolset.add_function(_forget_tool(store, player), description=FORGET_DESCRIPTION)
    return toolset
