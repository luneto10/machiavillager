"""The memory tools the model may call: remember a lasting fact about a player (or what another
player said about a third), forget one, call out a lie, make a promise, and ask a player for an
item for his plans."""

import logging
from collections.abc import Awaitable, Callable
from typing import Final

from pydantic_ai.toolsets import FunctionToolset

from machiavillager.application.ports import MemoryStore
from machiavillager.domain.debt_rules import item_id, request_days
from machiavillager.infrastructure.world_memory import LIE_NOTED, PROMISE_MADE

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
# A lie is called out and a promise made only to the player who is speaking, never to a bystander.
NOT_THE_SPEAKER: Final = "refused: only to the player you are talking to"

REMEMBER_DESCRIPTION: Final = (
    "Note a lasting fact about the player you are talking to, under a short key: a name they "
    "prefer, a like, a dislike, a promise, a grudge. Same key replaces the old note. Pass about "
    "only when this player told you something about another player: give that player's exact "
    "name, and text is the claim without the name (for example 'stole bread'). Such a note is "
    "hearsay, sourced to this player."
)
FORGET_DESCRIPTION: Final = (
    "Delete the note with this key. Call it when the player says it is wrong."
)
CALL_OUT_LIE_DESCRIPTION: Final = (
    "Call out the player you are talking to for a lie. Use it only when their statement "
    "contradicts a fact shown in your prompt (an open request with the amount paid, the ledger, "
    "or a system line), never on a hunch. Pass their exact name, what they claimed, and the real "
    "fact with its number. It lowers how you feel about them a little and is kept as a note."
)
MAKE_PROMISE_DESCRIPTION: Final = (
    "Commit to something with the player you are talking to: a promise you will keep (a reward) "
    "or a threat you will carry out (a punishment). Pass their exact name, kind ('promise' or "
    "'threat'), the text in your own words, and goal_id when it is about one of your requests. At "
    "most 5 are open at once; the oldest lapses when a new one would pass that."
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


def _is_speaker(player: str, name: str) -> bool:
    """Whether the name given is the player who is speaking; an unknown speaker matches nobody."""

    return bool(name) and player.strip().casefold() == name.casefold()


def _remember_tool(store: MemoryStore, player: str, name: str) -> Callable[..., str]:
    def remember(key: str, text: str, about: str | None = None) -> str:
        result = store.remember(player, key, text, about=about, source=name or None)
        logger.info("memory remember ok=%s", not result.startswith("refused"))
        return result

    return remember


def _forget_tool(store: MemoryStore, player: str) -> Callable[[str], str]:
    def forget(key: str) -> str:
        result = store.forget(player, key)
        logger.info("memory forget ok=%s", not result.startswith("refused"))
        return result

    return forget


def _call_out_lie_tool(
    store: MemoryStore,
    player_id: str,
    name: str,
    nudge: Callable[[], Awaitable[None]] | None,
) -> Callable[[str, str, str], Awaitable[str]]:
    async def call_out_lie(player: str, claim: str, fact: str) -> str:
        if not _is_speaker(player, name):
            return NOT_THE_SPEAKER
        result = store.call_out_lie(player_id, claim, fact)
        logger.info("lie called out ok=%s", result == LIE_NOTED)
        # The affinity drop is sent only for a lie that was recorded, never for a refused one.
        if result == LIE_NOTED and nudge is not None:
            await nudge()
        return result

    return call_out_lie


def _make_promise_tool(store: MemoryStore, player_id: str, name: str) -> Callable[..., str]:
    def make_promise(player: str, kind: str, text: str, goal_id: int | None = None) -> str:
        if not _is_speaker(player, name):
            return NOT_THE_SPEAKER
        result = store.make_promise(player_id, name, kind, text, goal_id)
        logger.info("promise made ok=%s", result == PROMISE_MADE)
        return result

    return make_promise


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
    track_debt: Callable[[int, str, str, int, int], Awaitable[str | None]] | None = None,
    *,
    name: str = "",
    nudge: Callable[[], Awaitable[None]] | None = None,
    speaker: str | None = None,
    day: int | None = None,
) -> FunctionToolset:
    """The memory toolset: remember, set_goal, call_out_lie and make_promise; forget once there is
    a note to forget. name is the speaker's exact name, which lies and promises must match.

    The story tools (set_epithet, mark_moment, forget_moment) come with the speaker's name, which
    is the only player they may name; without it they are not offered.
    """

    toolset = FunctionToolset()
    toolset.add_function(_remember_tool(store, player, name), description=REMEMBER_DESCRIPTION)
    toolset.add_function(_set_goal_tool(store, track_debt), description=SET_GOAL_DESCRIPTION)
    toolset.add_function(
        _call_out_lie_tool(store, player, name, nudge), description=CALL_OUT_LIE_DESCRIPTION
    )
    toolset.add_function(
        _make_promise_tool(store, player, name), description=MAKE_PROMISE_DESCRIPTION
    )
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
