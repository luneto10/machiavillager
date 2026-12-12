"""Builds the chat messages for one batch of lines. Pure: no provider types, no I/O."""

from typing import Final

from machiavillager.application.prompt_builder import (
    PROFANITY_RULES,
    ProfanityLevel,
    PromptMessage,
    persona_for_phase,
)
from machiavillager.domain.npc_state import affinity_words, band_sample_value, register_words
from machiavillager.domain.protocol import LineKind
from machiavillager.domain.protocol.common import NpcBand, NpcMood, NpcPhase

# The rules and the persona carry the whole request, so the user message only asks for it.
BATCH_USER_MESSAGE: Final = "Write the lines."

# What each kind of line is for, and the placeholders it must carry. Braces stay literal text here.
KIND_RULES: Final[dict[LineKind, str]] = {
    "bark": (
        "Kind bark: a quick call to one nearby player. Use ONLY {player}, in most lines; "
        "never {x} or {z}. e.g. 'Hey {player}, careful with that lava.' "
        "Translate the idea into the target language; never copy the example. "
        "Speak TO the player in the second person. Use {player} only as a call or address "
        "(for example at the start followed by a comma, or at the end), never as the subject "
        "of a sentence about them."
    ),
    "hint": (
        "Kind hint: he tells one player about a village he saw. Include {player}, {x} and {z} in "
        "EVERY line; x and z are the village coordinates. Each line tells {player} about a village "
        "he saw and gives where it is, as a sentence that uses the coordinates, e.g. "
        "'{player}, did you see the village at {x}, {z}? "
        "So disorganized, someone should take charge.' "
        "Another shape: 'Between us, {player}: the village at {x}, {z} has too many emeralds "
        "and too few leaders.' "
        "Translate the idea into the target language; never copy the example. "
        "A line without {x} and {z} is wrong. "
        "Write the coordinates as '{x}, {z}'. "
        "Speak TO the player in the second person. Use {player} only as a call or address "
        "(for example at the start followed by a comma, or at the end), never as the subject "
        "of a sentence about them."
    ),
    "mutter": (
        "Kind mutter: said to himself, to no one. Complain or scheme about the game, the world, "
        "his luck or his plans. Never address anyone in the second person: no 'you' or 'your'. "
        "e.g. 'Gravel always falls on the one who digs.' "
        "Translate the idea into the target language; never copy the example."
    ),
    "hurt": (
        "Kind hurt: he has just been hit by this player and yells at them. "
        "One very short reaction, at most 6 words. "
        "Use {player} at most once, as a call or address, or not at all. "
        "e.g. 'Ow, {player}! Watch it.' "
        "Translate the idea into the target language; never copy the example. "
        "Speak TO the player in the second person. Use {player} only as a call or address "
        "(for example at the start followed by a comma, or at the end), never as the subject "
        "of a sentence about them."
    ),
    "teleport": (
        "Kind teleport: he has just teleported to catch up with the player, and says one very "
        "short line, at most 6 words. Write no names and no placeholders. "
        "e.g. 'Finally, I caught up.' "
        "Translate the idea into the target language; never copy the example."
    ),
    "meeting_opening": (
        "Kind meeting_opening: the greeting that opens a meeting HE summoned with this player. "
        "He called the meeting and the player came because he asked: never write as if the player "
        "came to ask for something or to beg a favor. "
        "Include {player} in EVERY line, as a call or address (for example at the start followed "
        "by a comma). e.g. '{player}, sit down, we need to talk.' "
        "Translate the idea into the target language; never copy the example. "
        "Speak TO the player in the second person. Use {player} only as a call or address "
        "(for example at the start followed by a comma, or at the end), never as the subject "
        "of a sentence about them."
    ),
    "meeting_status": (
        "Kind meeting_status: he tells the player what he has been up to lately, in the story "
        "phase given by the persona. Write no names and no placeholders. "
        "e.g. 'I have been counting seeds all week.' "
        "Translate the idea into the target language; never copy the example."
    ),
    "meeting_village": (
        "Kind meeting_village: he points out a village he found, during the meeting. Include {x} "
        "and {z} in EVERY line; x and z are the village coordinates. "
        "e.g. 'I found a village at {x}, {z}, worth a look.' "
        "Translate the idea into the target language; never copy the example. "
        "A line without {x} and {z} is wrong. "
        "Write the coordinates as '{x}, {z}'. "
        "Use {player} only as a call or address (for example at the start followed by a comma, "
        "or at the end), never as the subject of a sentence about them."
    ),
    "meeting_bond": (
        "Kind meeting_bond: one line about how he feels about this player. The feeling line below "
        "sets it; follow it. Write no names and no placeholders. "
        "e.g. 'Hm. I have my opinion of you.' "
        "Translate the idea into the target language; never copy the example."
    ),
    "meeting_independence": (
        "Kind meeting_independence: he says he does things on his own lately and needs no "
        "babysitter. Write no names and no placeholders. "
        "e.g. 'I dig my own holes now, thanks.' "
        "Translate the idea into the target language; never copy the example."
    ),
    "meeting_closing": (
        "Kind meeting_closing: he dismisses the player and ends the meeting. "
        "Write no names and no placeholders. "
        "e.g. 'That is all, you may go.' "
        "Translate the idea into the target language; never copy the example."
    ),
}

# The brace rule per kind: a mutter is told no braces at all, so no placeholder name reaches it.
BRACE_RULES: Final[dict[LineKind, str]] = {
    "bark": "The only brace allowed is {player}; write no other braces.",
    "hint": "The only braces allowed are {player}, {x} and {z}; write no other braces.",
    "mutter": "Write no braces at all.",
    "hurt": "The only brace allowed is {player}, at most once; write no other braces.",
    "teleport": "Write no braces at all.",
    "meeting_opening": "The only brace allowed is {player}; write no other braces.",
    "meeting_status": "Write no braces at all.",
    "meeting_village": "The only braces allowed are {player}, {x} and {z}; write no other braces.",
    "meeting_bond": "Write no braces at all.",
    "meeting_independence": "Write no braces at all.",
    "meeting_closing": "Write no braces at all.",
}

# The tone per mood, so each mood gets its own bite instead of one vague word.
MOOD_RULES: Final[dict[NpcMood, str]] = {
    "calm": (
        "Mood calm: warm and playful. Tease like a friend; no insults and no cursing at the player."
    ),
    "bored": (
        "Mood bored: sarcastic. Poke the player for a reaction, a mild dig, no heavy insults."
    ),
    "irritated": "Mood irritated: fuming. Roast the player by name, heavy insults allowed.",
}


# The kinds that talk about his plans: how much he tells depends on his trust in the player.
SECRET_KINDS: Final[tuple[LineKind, ...]] = ("meeting_status", "meeting_independence")

# How much of his plans he gives away per band. The register only sets the tone, not the content.
SECRECY_RULES: Final[dict[NpcBand, str]] = {
    "despised": (
        "Secrecy: he reveals nothing about his plans, projects or what he has been doing. "
        "He says plainly, in his own words, that it is none of their business."
    ),
    "distrusted": (
        "Secrecy: he reveals nothing about his plans, projects or what he has been doing. "
        "He says plainly, in his own words, that he does not discuss it with them."
    ),
    "neutral": (
        "Secrecy: he stays vague. He may hint that something is going on, with no names, "
        "places or details."
    ),
    "liked": ("Secrecy: he may hint at his plans in his own words, without the full details."),
    "adored": ("Secrecy: he may share his plans openly, as he would with family."),
}


# Meeting lines are drawn one per topic from separate pools, so each one has to stand on its own.
MEETING_CLARITY: Final = (
    "Clarity: the line must make sense on its own, as part of a short serious meeting he called. "
    "Say something concrete and plain; no random jokes, no absurd comparisons, "
    "no unrelated topics.\n"
)

# He cannot see the world in these prompts, so any claim about it would be made up.
WORLD_RULE: Final = (
    "Never state anything about the current weather, the time of day or his surroundings: "
    "he cannot see them right now.\n"
)


def _secrecy_rule(kind: LineKind, band: NpcBand | None) -> str:
    """The secrecy line for a kind that talks about his plans, or nothing for the other kinds."""

    # Only plan-talking kinds with a band get it; the secrecy rule wins over the kind rule.
    if kind not in SECRET_KINDS or band is None:
        return ""
    return f"{SECRECY_RULES[band]} This secrecy rule wins over the kind rule above.\n"


def _band_rule(band: NpcBand) -> str:
    """The feeling line for one band, with the same words the chat prompt uses."""

    # The band stands for a value the prompt never shows; its words carry the feeling instead.
    value = band_sample_value(band)
    return f"How he feels about this player: {affinity_words(value)}. {register_words(value)}"


def build_batch_prompt(
    persona: str,
    kind: LineKind,
    phase: NpcPhase,
    mood: NpcMood,
    *,
    language: str,
    profanity: ProfanityLevel,
    count: int,
    band: NpcBand | None = None,
) -> list[PromptMessage]:
    """Batch rules, the phase's persona and the profanity rule as system text, then the request."""

    # Only a banded kind names a feeling; the other kinds get no such line.
    feeling = f"{_band_rule(band)}\n" if band is not None else ""
    secrecy = _secrecy_rule(kind, band)
    clarity = MEETING_CLARITY if kind.startswith("meeting_") else ""

    # Written as plain text: the model needs exact placeholders, so no format string is used.
    # The brace rule is the one the contract enforces, so the model sees it before it writes.
    rules = (
        f"Write {count} different lines he says out loud, on his own, in the language with tag "
        f"{language}.\n"
        "Each line is at most 120 characters. Spoken words only: no stage directions, no emoji, "
        "no written laughter.\n"
        "Write normal sentences with capital letters and punctuation; the lines are read aloud.\n"
        "Never use em dashes or en dashes; use commas or periods.\n"
        "Vary the jokes and the openings; no two lines start the same way.\n"
        "At most one line of the whole batch may mention missing pumpkin pie, in passing.\n"
        f"{MOOD_RULES[mood]}\n"
        "The mood sets only the tone. The kind rule below always wins.\n"
        f"{KIND_RULES[kind]}\n"
        f"{BRACE_RULES[kind]}\n"
        f"{feeling}"
        f"{secrecy}"
        f"{clarity}"
        f"{WORLD_RULE}"
        "Answer by calling deliver_lines once with the lines array, and nothing else."
    )

    # Same order as the chat prompt: rules first, then persona, then profanity.
    return [
        PromptMessage("system", rules),
        PromptMessage("system", persona_for_phase(persona, phase)),
        PromptMessage("system", PROFANITY_RULES[profanity]),
        PromptMessage("user", BATCH_USER_MESSAGE),
    ]
