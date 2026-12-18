"""The memory tools the model may call: remember a lasting fact about a player, and forget one."""

import logging
from collections.abc import Callable
from typing import Final

from pydantic_ai.toolsets import FunctionToolset

from machiavillager.application.ports import MemoryStore

logger = logging.getLogger(__name__)

REMEMBER_DESCRIPTION: Final = (
    "Note a lasting fact about the player you are talking to, under a short key: a name they "
    "prefer, a like, a dislike, a promise, a grudge. Same key replaces the old note."
)
FORGET_DESCRIPTION: Final = (
    "Delete the note with this key. Call it when the player says it is wrong."
)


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


def memory_toolset(store: MemoryStore, player: str, has_memories: bool) -> FunctionToolset:
    """A toolset with remember, and forget only when the player has a note to forget."""

    toolset = FunctionToolset()
    toolset.add_function(_remember_tool(store, player), description=REMEMBER_DESCRIPTION)
    if has_memories:
        toolset.add_function(_forget_tool(store, player), description=FORGET_DESCRIPTION)
    return toolset
