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
from machiavillager.domain.plan import plan_facts
from machiavillager.domain.protocol import MeetingNeededData, MeetingReplyData
from machiavillager.domain.protocol.common import NpcBand, Scheme

# How much of his plans he gives away per band. The register only sets the tone, not the content.
SECRECY_RULES: Final[dict[NpcBand, str]] = {band.name: band.secrecy for band in AFFINITY_BANDS}

# He cannot see the world in these prompts, so any claim about it would be made up.
WORLD_RULE: Final = (
    "Never state anything about the current weather, the time of day or his surroundings: "
    "he cannot see them right now.\n"
)


def briefing_secrecy(briefing: MeetingNeededData | MeetingReplyData) -> str:
    """The secrecy rule for a meeting: the stance decides first, then his feelings."""

    return SECRECY_RULES[secrecy_band(briefing.affinity, briefing.stance)]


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
    # The plan itself, only when the band may hear it: the brand and how it is built.
    if shown is not None:
        lines.append(plan_facts(shown))
    lines.append(f"His independence: {independence_words(briefing.independence)}.")
    return lines
