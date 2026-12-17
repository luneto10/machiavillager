"""The look tools the model may call: one small tool per world fact, offered when the gate opens."""

import logging
from collections.abc import Awaitable, Callable
from typing import Final

from pydantic_ai.toolsets import FunctionToolset

from machiavillager.application.ports import WorldLook
from machiavillager.domain.perception import Need
from machiavillager.domain.perception_tables import ORES, STRUCTURES
from machiavillager.domain.protocol.common import QueryKind

logger = logging.getLogger(__name__)

# Said when a fact cannot be checked, so the model admits it instead of inventing one.
NOTHING_FOUND: Final = "nothing could be checked"
# The English names the tables map to: the only ore and structure ids a tool may ask the mod for.
ORE_NAMES: Final = tuple(dict.fromkeys(ORES.values()))
STRUCTURE_NAMES: Final = tuple(dict.fromkeys(STRUCTURES.values()))

# What the model reads about each tool; the lists come from the same tables the detector uses.
TOOL_DESCRIPTIONS: Final[dict[QueryKind, str]] = {
    "village": "the nearest village",
    "structure": f"the nearest structure: {', '.join(STRUCTURE_NAMES)}",
    "ore": f"the nearest ore: {', '.join(ORE_NAMES)}",
    "recipe": "how to craft an item, by its english item id",
    "nearby": "players and mobs around you",
    "player": "the health, hunger, held item and target block of the player talking to you",
    "world": "biome, time, weather, difficulty, light",
}


async def _ask(look: WorldLook, need: Need) -> str:
    """The facts for one need, joined; a failure logs its type name and reads as nothing found."""

    try:
        facts = await look.fetch(need)
    except Exception as error:
        # Type name only: the error text stays out of the log, as for the other failures.
        logger.info("look tool failed: %s", type(error).__name__)
        return NOTHING_FOUND
    return "\n".join(facts) if facts else NOTHING_FOUND


def _village_tool(look: WorldLook) -> Callable[[], Awaitable[str]]:
    async def village() -> str:
        return await _ask(look, Need("village"))

    return village


def _structure_tool(look: WorldLook) -> Callable[[str], Awaitable[str]]:
    async def structure(name: str) -> str:
        if name not in STRUCTURE_NAMES:
            return NOTHING_FOUND
        return await _ask(look, Need("structure", name))

    return structure


def _ore_tool(look: WorldLook) -> Callable[[str], Awaitable[str]]:
    async def ore(name: str) -> str:
        if name not in ORE_NAMES:
            return NOTHING_FOUND
        return await _ask(look, Need("ore", name))

    return ore


def _recipe_tool(look: WorldLook) -> Callable[[str], Awaitable[str]]:
    async def recipe(item: str) -> str:
        return await _ask(look, Need("recipe", item))

    return recipe


def _nearby_tool(look: WorldLook) -> Callable[[], Awaitable[str]]:
    async def nearby() -> str:
        return await _ask(look, Need("nearby"))

    return nearby


def _my_state_tool(look: WorldLook) -> Callable[[], Awaitable[str]]:
    async def my_state() -> str:
        # The uuid of the player is filled in by the fetch, as for every player need.
        return await _ask(look, Need("player"))

    return my_state


def _world_state_tool(look: WorldLook) -> Callable[[], Awaitable[str]]:
    async def world_state() -> str:
        return await _ask(look, Need("world"))

    return world_state


# One builder per kind; the tool's name is its function's name, so each builder names it.
_BUILDERS: Final[dict[QueryKind, Callable[[WorldLook], Callable[..., Awaitable[str]]]]] = {
    "village": _village_tool,
    "structure": _structure_tool,
    "ore": _ore_tool,
    "recipe": _recipe_tool,
    "nearby": _nearby_tool,
    "player": _my_state_tool,
    "world": _world_state_tool,
}


def look_toolset(look: WorldLook) -> FunctionToolset:
    """A toolset with one tool for each offered kind, and no tool for any other."""

    toolset = FunctionToolset()
    for kind in look.offered:
        tool = _BUILDERS[kind](look)
        toolset.add_function(tool, description=TOOL_DESCRIPTIONS[kind])
    return toolset
