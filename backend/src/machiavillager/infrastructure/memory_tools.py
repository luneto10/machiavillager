"""The memory tools the model may call: remember a lasting fact about a player, forget one, and
set a goal of his or mark one finished."""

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
SET_GOAL_DESCRIPTION: Final = (
    "Set a goal: something YOU want to achieve, such as 'make luneto10 pay back the emeralds' or "
    "'get the bakery rebuilt'. Create one only when the conversation gives you a real reason. "
    "Give the player's name when the goal is about one."
)
UPDATE_GOAL_DESCRIPTION: Final = (
    "Mark one of your goals, by its id, as completed, failed or abandoned, when it happens or you "
    "give it up."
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


def _set_goal_tool(store: MemoryStore) -> Callable[[str, str | None], str]:
    def set_goal(text: str, player: str | None = None) -> str:
        result = store.set_goal(text, player)
        logger.info("goal set ok=%s", not result.startswith("refused"))
        return result

    return set_goal


def _update_goal_tool(store: MemoryStore) -> Callable[[int, str], str]:
    def update_goal(goal_id: int, status: str) -> str:
        result = store.update_goal(goal_id, status)
        logger.info("goal update ok=%s", not result.startswith("refused"))
        return result

    return update_goal


def memory_toolset(
    store: MemoryStore, player: str, has_memories: bool, has_goals: bool
) -> FunctionToolset:
    """A toolset with remember and set_goal; forget and update_goal once there is one to change."""

    toolset = FunctionToolset()
    toolset.add_function(_remember_tool(store, player), description=REMEMBER_DESCRIPTION)
    toolset.add_function(_set_goal_tool(store), description=SET_GOAL_DESCRIPTION)
    if has_memories:
        toolset.add_function(_forget_tool(store, player), description=FORGET_DESCRIPTION)
    if has_goals:
        toolset.add_function(_update_goal_tool(store), description=UPDATE_GOAL_DESCRIPTION)
    return toolset
