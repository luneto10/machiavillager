"""Which action tools a line may use: a broad, high-recall gate, run on every chat line.

Pure: no I/O, no LLM. A word that opens a tool for a line that did not need it costs nothing but
one more tool in the list; a miss means he cannot act when the player asks.
"""

import re
from typing import Final, Literal

from machiavillager.domain.action_tables import FOLLOW_WORDS, SOUND_WORDS, STOP_WORDS
from machiavillager.domain.perception import normalize

ActionKind = Literal["follow", "stop_following", "play_sound"]


def _group(words: tuple[str, ...]) -> re.Pattern[str]:
    return re.compile(rf"\b(?:{'|'.join(words)})\b")


FOLLOW_PATTERN: Final = _group(FOLLOW_WORDS)
STOP_PATTERN: Final = _group(STOP_WORDS)
SOUND_PATTERN: Final = _group(SOUND_WORDS)


def offered_actions(text: str, comes: bool) -> tuple[ActionKind, ...]:
    """The action tools worth offering for this line, in a fixed order; empty for plain chat.

    Follow is offered only when comes is True: the mod's rule said he would go to the player.
    """

    normalized = normalize(text)
    offered: list[ActionKind] = []
    if comes and FOLLOW_PATTERN.search(normalized) is not None:
        offered.append("follow")
    if STOP_PATTERN.search(normalized) is not None:
        offered.append("stop_following")
    if SOUND_PATTERN.search(normalized) is not None:
        offered.append("play_sound")
    return tuple(offered)
