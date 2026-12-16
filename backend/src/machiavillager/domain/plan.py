"""The plan the world rolled: how the Emerald Empire is built, and the post he offers an ally.

The mod rolls the scheme once per world and sends it. The backend only says it in words; it never
picks or changes it. The model never sees the scheme value, only these words.
"""

from typing import Final

from machiavillager.domain.npc_state import secrecy_band
from machiavillager.domain.protocol.common import NpcBand, Scheme, Stance

# The brand is the same in every world; only the way it is built changes.
BRAND: Final = "the Emerald Empire"

# One plain sentence per scheme, written so it reads after "built as".
SCHEME_WORDS: Final[dict[Scheme, str]] = {
    "legion": "an empire held by an army: he wants generals and soldiers under his command.",
    "emerald_bank": (
        "an empire built on a monopoly of emeralds and trade: he wants treasurers and traders."
    ),
    "the_order": (
        "an empire held by devotion, like a cult around him: he wants prophets and believers."
    ),
}

# The post he offers an ally in the question, in English.
# The model writes the post in the language of the talk.
SCHEME_ROLES: Final[dict[Scheme, str]] = {
    "legion": "general",
    "emerald_bank": "treasurer",
    "the_order": "prophet",
}

# Bands where he is open about the plan. Despised and distrusted hear none of it.
PLAN_VISIBLE_BANDS: Final[frozenset[NpcBand]] = frozenset({"neutral", "liked", "adored"})


def plan_visible(band: NpcBand) -> bool:
    """Whether he may talk about his plan to a player in this band."""

    # The set covers the bands where he is open; every other band keeps the plan secret.
    return band in PLAN_VISIBLE_BANDS


def shown_scheme(scheme: Scheme | None, affinity: int, stance: Stance | None) -> Scheme | None:
    """The scheme when his plan may be said to this player, otherwise None."""

    # No scheme (unknown to the mod), or a band that hears none of the plan: nothing is said.
    if scheme is None or not plan_visible(secrecy_band(affinity, stance)):
        return None
    return scheme


def plan_facts(scheme: Scheme) -> str:
    """The plan as one fact line for the prompt: the brand and how it is built."""

    # The sentence is shared by the meeting, the reply and the chat prompts, so it is written once.
    return f"His plan: {BRAND}, built as {SCHEME_WORDS[scheme]}"
