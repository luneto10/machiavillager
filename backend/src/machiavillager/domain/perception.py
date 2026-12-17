"""Finds which world facts a player's line asks for. Pure: no I/O, no LLM, one pass over the text.

The patterns are compiled once, at import, so a call only scans the line.
"""

import re
import unicodedata
from dataclasses import dataclass
from typing import Final

from machiavillager.domain.perception_tables import (
    ARMOR_MATERIALS,
    ARMOR_PIECES,
    ITEMS,
    LOCATION_CUES,
    NEARBY_CUES,
    NEARBY_PLACE_CUES,
    NEARBY_SUBJECTS,
    NEARBY_WORDS,
    ORES,
    PLAYER_HELD_CUES,
    PLAYER_HOW_CUES,
    PLAYER_LOOK_CUES,
    PLAYER_STATE_CUES,
    PLAYER_STATE_WORDS,
    RECIPE_DETERMINERS,
    STRONG_RECIPE_CUES,
    STRUCTURES,
    TOOL_MATERIALS,
    TOOLS,
    VILLAGE_WORDS,
    WEAK_RECIPE_CUES,
    WORLD_BIOME_CUES,
    WORLD_DIFFICULTY_CUES,
    WORLD_TIME_CUES,
    WORLD_WEATHER_CUES,
)
from machiavillager.domain.protocol.common import QueryKind

# Three is the most the contract accepts in one query; the rest would be dropped anyway.
MAX_NEEDS: Final = 3
NON_WORD: Final = re.compile(r"[^a-z0-9]+")


@dataclass(frozen=True)
class Need:
    """One thing to look up in the world: its kind, and the name or item id when it has one."""

    kind: QueryKind
    arg: str | None = None


@dataclass(frozen=True)
class Detection:
    """The needs found in one line. unresolved means he asked for a recipe he cannot name."""

    needs: tuple[Need, ...] = ()
    unresolved: bool = False

    @property
    def asked_world(self) -> bool:
        return bool(self.needs) or self.unresolved


def _alternation(words: tuple[str, ...] | dict[str, str]) -> str:
    # Longest first, so "fortaleza do nether" wins over "fortaleza" in the same spot.
    return "|".join(re.escape(word) for word in sorted(words, key=len, reverse=True))


def _any_of(cues: tuple[str, ...]) -> re.Pattern[str]:
    return re.compile(rf"\b(?:{'|'.join(cues)})\b")


def _word_group(words: tuple[str, ...] | dict[str, str]) -> re.Pattern[str]:
    return re.compile(rf"\b({_alternation(words)})\b")


_LOCATION: Final = _any_of(LOCATION_CUES)
_NEARBY_CUE: Final = _any_of(NEARBY_CUES)
# A weak cue counts only when a determiner follows it, so "como faco pra te ajudar" is no recipe.
_RECIPE_CUE: Final = re.compile(
    rf"\b(?:{'|'.join(STRONG_RECIPE_CUES)})\b"
    rf"|\b(?:{'|'.join(WEAK_RECIPE_CUES)})\s+(?:{'|'.join(RECIPE_DETERMINERS)})\b"
)
_VILLAGE: Final = _any_of(VILLAGE_WORDS)
_NEARBY: Final = _any_of(NEARBY_WORDS)
_NEARBY_SUBJECT: Final = _any_of(NEARBY_SUBJECTS)
_NEARBY_PLACE: Final = _any_of(NEARBY_PLACE_CUES)
_ORE: Final = _word_group(ORES)
_STRUCTURE: Final = _word_group(STRUCTURES)
_ITEM: Final = _word_group(ITEMS)
_PLAYER: Final = _any_of(PLAYER_STATE_CUES + PLAYER_HELD_CUES + PLAYER_LOOK_CUES)
_HOW_AM_I: Final = _any_of(PLAYER_HOW_CUES)
_STATE_WORD: Final = _any_of(PLAYER_STATE_WORDS)
_WORLD: Final = _any_of(
    WORLD_TIME_CUES + WORLD_WEATHER_CUES + WORLD_BIOME_CUES + WORLD_DIFFICULTY_CUES
)


def _composed(pieces: dict[str, str], materials: dict[str, str]) -> re.Pattern[str]:
    # The material must sit next to its piece, so "ferro e ... picareta de diamante" is diamond.
    piece = _alternation(pieces)
    material = _alternation(materials)
    return re.compile(
        rf"\b({piece})\b(?: (?:de|do|da|of))? ({material})\b|\b({material}) ({piece})\b"
    )


# Each entry is (pattern, its piece table, its material table), tried in this order.
_COMPOSED: Final = (
    (_composed(TOOLS, TOOL_MATERIALS), TOOLS, TOOL_MATERIALS),
    (_composed(ARMOR_PIECES, ARMOR_MATERIALS), ARMOR_PIECES, ARMOR_MATERIALS),
)


def normalize(text: str) -> str:
    """Lowercase, accents stripped, only letters, digits and single spaces left."""

    decomposed = unicodedata.normalize("NFKD", text.lower())
    unaccented = "".join(char for char in decomposed if not unicodedata.combining(char))
    return " ".join(NON_WORD.sub(" ", unaccented).split())


def resolve_item(normalized: str) -> str | None:
    """The item id a normalized line names, or None. A bare tool, like a pickaxe, is no item."""

    for pattern, pieces, materials in _COMPOSED:
        found = pattern.search(normalized)
        if found is not None:
            # Groups 1 and 2 are piece then material; groups 3 and 4 are material then piece.
            if found.group(1) is not None:
                piece, material = found.group(1), found.group(2)
            else:
                piece, material = found.group(4), found.group(3)
            return f"{materials[material]}_{pieces[piece]}"

    flat = _ITEM.search(normalized)
    return ITEMS[flat.group(1)] if flat is not None else None


def _unique(values: list[str]) -> list[str]:
    return list(dict.fromkeys(values))


def _located_needs(normalized: str) -> list[Need]:
    """Ore, structure and village: each needs an alias and a location cue."""

    if _LOCATION.search(normalized) is None:
        return []

    needs = [Need("ore", ORES[name]) for name in _unique(_ORE.findall(normalized))]
    structures = _unique(_STRUCTURE.findall(normalized))
    needs += [Need("structure", STRUCTURES[name]) for name in structures]
    if _VILLAGE.search(normalized) is not None:
        needs.append(Need("village"))
    return needs


def _recipe_need(normalized: str) -> tuple[Need | None, bool]:
    """The recipe need, and whether he asked for one he cannot name."""

    if _RECIPE_CUE.search(normalized) is None:
        return None, False
    item = resolve_item(normalized)
    if item is None:
        return None, True
    return Need("recipe", item), False


def _is_ingredient(need: Need, item: str | None) -> bool:
    """An ore that is part of the item asked for, like diamond in diamond_pickaxe."""

    return item is not None and need.kind == "ore" and need.arg in item.split("_")


def _asks_nearby(normalized: str) -> bool:
    """Mobs or players named with a cue, or a who-question with a place cue."""

    named = _NEARBY_CUE.search(normalized) is not None and _NEARBY.search(normalized) is not None
    asked = (
        _NEARBY_PLACE.search(normalized) is not None
        and _NEARBY_SUBJECT.search(normalized) is not None
    )
    return named or asked


def _asks_player(normalized: str) -> bool:
    """He asks about himself: his state, what he holds, or what he looks at."""

    if _PLAYER.search(normalized) is not None:
        return True
    # "como estou" is ordinary chat on its own, so it needs a state word after it.
    return _HOW_AM_I.search(normalized) is not None and _STATE_WORD.search(normalized) is not None


def _asks_world(normalized: str) -> bool:
    """He asks about the world's time, weather, biome, difficulty or light."""

    return _WORLD.search(normalized) is not None


def with_player(needs: tuple[Need, ...], player_uuid: str) -> tuple[Need, ...]:
    """Fill the uuid of each player need: the mod finds the player by it."""

    return tuple(
        Need(need.kind, player_uuid) if need.kind == "player" and need.arg is None else need
        for need in needs
    )


def detect(text: str) -> Detection:
    """The world needs a player's line asks for, in priority order, at most MAX_NEEDS."""

    normalized = normalize(text)
    recipe, unresolved = _recipe_need(normalized)
    item = recipe.arg if recipe is not None else None
    # The ore in a recipe is an ingredient, not a place to look for, so it is not asked again.
    located = [need for need in _located_needs(normalized) if not _is_ingredient(need, item)]
    needs = [*([recipe] if recipe is not None else []), *located]

    if _asks_nearby(normalized):
        needs.append(Need("nearby"))
    # The player's own facts come before the world's: his state matters more than the weather.
    if _asks_player(normalized):
        needs.append(Need("player"))
    if _asks_world(normalized):
        needs.append(Need("world"))

    capped = tuple(dict.fromkeys(needs))[:MAX_NEEDS]
    return Detection(needs=capped, unresolved=unresolved)
