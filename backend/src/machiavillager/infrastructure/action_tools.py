"""The action tools the model may call: one small tool per game action, when the gate opens."""

from collections.abc import Awaitable, Callable
from typing import Final, get_args

from pydantic_ai.toolsets import FunctionToolset

from machiavillager.application.ports import GameActions
from machiavillager.domain.action_gate import ActionKind
from machiavillager.domain.protocol.common import SoundName

# Said when the model asks for a sound outside the allowlist: a result it reads, not an error.
INVALID_SOUND: Final = "refused: that is not a sound you can play"
SOUND_NAMES: Final = get_args(SoundName)


def _follow_tool(actions: GameActions) -> Callable[[], Awaitable[str]]:
    async def follow_me() -> str:
        return await actions.run("follow", None)

    return follow_me


def _stop_following_tool(actions: GameActions) -> Callable[[], Awaitable[str]]:
    async def stop_following() -> str:
        return await actions.run("stop_following", None)

    return stop_following


def _play_sound_tool(actions: GameActions) -> Callable[[str], Awaitable[str]]:
    # A plain str, not SoundName: a name outside the list must come back as a result, not raise.
    async def play_sound(name: str) -> str:
        if name not in SOUND_NAMES:
            return INVALID_SOUND
        return await actions.run("play_sound", name)

    return play_sound


# The description the model reads for each tool; the tool's name is its function's name.
_DESCRIPTIONS: Final[dict[ActionKind, str]] = {
    "follow": "Follow the player who is talking to you. Call it when you agree to come with them.",
    "stop_following": "Stop following the player who is talking to you and stay where you are.",
    "play_sound": ("Play one sound near you. The name is one of: " + ", ".join(SOUND_NAMES) + "."),
}
_BUILDERS: Final[dict[ActionKind, Callable[[GameActions], Callable[..., Awaitable[str]]]]] = {
    "follow": _follow_tool,
    "stop_following": _stop_following_tool,
    "play_sound": _play_sound_tool,
}


def action_toolset(actions: GameActions) -> FunctionToolset:
    """A toolset with one tool for each offered action, and no tool for any other."""

    toolset = FunctionToolset()
    for kind in actions.offered:
        toolset.add_function(_BUILDERS[kind](actions), description=_DESCRIPTIONS[kind])
    return toolset
