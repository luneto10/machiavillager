"""Prompt pieces shared by more than one prompt builder. Pure: no provider types, no I/O."""

from typing import Final

from machiavillager.domain.npc_state import (
    AFFINITY_BANDS,
    affinity_words,
    independence_words,
    mood_words,
    phase_words,
    register_words,
    secrecy_band,
    stance_words,
)
from machiavillager.domain.plan import BRAND, plan_facts
from machiavillager.domain.protocol import MeetingNeededData, MeetingReplyData
from machiavillager.domain.protocol.common import NpcBand, Scheme

# How much of his plans he gives away per band. The register only sets the tone, not the content.
SECRECY_RULES: Final[dict[NpcBand, str]] = {band.name: band.secrecy for band in AFFINITY_BANDS}

# He cannot see the world in these prompts, so any claim about it would be made up.
WORLD_RULE: Final = (
    "Never state anything about the current weather, the time of day or his surroundings: "
    "he cannot see them right now.\n"
)


# The stance words say the player refused him; without this the model wrote as if he had refused.
DISSIDENT_RULE: Final = (
    "This player turned down his proposal to join the plan. He did not refuse them, so he never "
    "says that he refused or decided against anything. He is cold, does not invite or insist, "
    "and may hint that he remembers the refusal."
)

# The model translates the brand differently each time unless the spelling is fixed per language.
BRAND_SPELLINGS: Final[dict[str, str]] = {"en": BRAND, "pt": "Império Esmeralda"}

# Chat has no language tag: he answers in the language of the player's line, so both are given.
CHAT_BRAND_RULE: Final = (
    f'Whenever you name his empire, write it exactly as "{BRAND_SPELLINGS["pt"]}" in Portuguese '
    f'and "{BRAND_SPELLINGS["en"]}" in English, the same every time. '
    "Do not bring it up unprompted: name it only when the player talks about the plan, power or "
    "the village's future; otherwise answer the question and leave it out."
)


def brand_rule(language: str) -> str:
    """The spelling rule for his empire's name in one language tag, or nothing if none is fixed."""

    # "pt-BR" and "pt" share one spelling, so only the primary subtag picks it.
    spelling = BRAND_SPELLINGS.get(language.split("-")[0].lower())
    if spelling is None:
        return ""
    return f'Whenever you name his empire, write it exactly as "{spelling}", the same every time.\n'


def briefing_secrecy(briefing: MeetingNeededData | MeetingReplyData) -> str:
    """The secrecy rule for a meeting: the stance decides first, then his feelings."""

    rule = SECRECY_RULES[secrecy_band(briefing.affinity, briefing.stance)]
    if briefing.stance == "dissident":
        return f"{rule} {DISSIDENT_RULE}"
    return rule


def briefing_facts(
    briefing: MeetingNeededData | MeetingReplyData, shown: Scheme | None
) -> list[str]:
    """The facts a meeting prompt opens with, in words. `shown` is the plan he may tell, if any."""

    # Words for the feelings and the stance, never the numbers: the model must not repeat them.
    lines = [
        f"Player: {briefing.player_name}.",
        f"His phase: {phase_words(briefing.phase)}.",
        f"His mood: {mood_words(briefing.mood)}.",
        f"Toward this player: {affinity_words(briefing.affinity)}. "
        f"{register_words(briefing.affinity)}",
        f"Toward his plan: {stance_words(briefing.stance)}.",
    ]
    if shown is not None:
        lines.append(plan_facts(shown))
    lines.append(f"His independence: {independence_words(briefing.independence)}.")
    return lines
