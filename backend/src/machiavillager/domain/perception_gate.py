"""Which look tools a line may use: a broad, high-recall gate, run when the detector found nothing.

Pure: no I/O, no LLM. The word groups are wider than the detector's cues on purpose: a line the gate
lets through costs one extra model call, while a miss means he cannot see the world at all.
"""

import re
from typing import Final

from machiavillager.domain.perception import normalize
from machiavillager.domain.perception_tables import (
    GATE_CRAFT_WORDS,
    GATE_PEOPLE_WORDS,
    GATE_PLACE_WORDS,
    GATE_SELF_WORDS,
    GATE_SURROUNDINGS_WORDS,
    GATE_THING_WORDS,
    GATE_WORLD_WORDS,
)
from machiavillager.domain.protocol.common import QueryKind

# The order the kinds are offered in; the result always follows it, whatever order the groups match.
KIND_ORDER: Final[tuple[QueryKind, ...]] = (
    "village",
    "structure",
    "ore",
    "recipe",
    "nearby",
    "player",
    "world",
)


def _group(words: tuple[str, ...]) -> re.Pattern[str]:
    return re.compile(rf"\b(?:{'|'.join(words)})\b")


# Each intent group, with the tool kinds it makes worth offering.
_GATE_GROUPS: Final = (
    (_group(GATE_PLACE_WORDS), ("village", "structure", "ore", "nearby")),
    (_group(GATE_THING_WORDS), ("village", "structure", "ore")),
    (_group(GATE_CRAFT_WORDS), ("recipe",)),
    (_group(GATE_PEOPLE_WORDS), ("nearby",)),
    (_group(GATE_SELF_WORDS), ("player",)),
    (_group(GATE_WORLD_WORDS), ("world",)),
    (_group(GATE_SURROUNDINGS_WORDS), ("nearby", "world")),
)


def offered_kinds(text: str) -> tuple[QueryKind, ...]:
    """The look tools worth offering for this line, in KIND_ORDER; empty for plain chat."""

    normalized = normalize(text)
    wanted: set[str] = set()
    for pattern, kinds in _GATE_GROUPS:
        if pattern.search(normalized) is not None:
            wanted.update(kinds)
    return tuple(kind for kind in KIND_ORDER if kind in wanted)
