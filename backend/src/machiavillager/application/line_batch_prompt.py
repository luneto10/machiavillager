"""Builds the chat messages for one batch of lines. Pure: no provider types, no I/O."""

from typing import Final

from machiavillager.application.prompt_builder import (
    PROFANITY_RULES,
    ProfanityLevel,
    PromptMessage,
    persona_for_phase,
)
from machiavillager.application.prompt_parts import SECRECY_RULES, WORLD_RULE
from machiavillager.domain.line_kinds import KIND_SPECS, PLAYER_SITUATIONS, KindSpec
from machiavillager.domain.npc_state import (
    BAND_NAMES,
    affinity_words,
    band_sample_value,
    register_words,
)
from machiavillager.domain.protocol import LineKind
from machiavillager.domain.protocol.common import NpcBand, NpcMood, NpcPhase, NpcSituation

# The rules and the persona carry the whole request, so the user message only asks for it.
BATCH_USER_MESSAGE: Final = "Write the lines."
BATCH_ANSWER: Final = "Answer by calling deliver_lines once with the lines array, and nothing else."
BAND_ANSWER: Final = (
    "Answer by calling deliver_band_lines once with the despised, distrusted, neutral, liked and "
    "adored arrays, and nothing else."
)

# What he mutters about in each situation. The despised player is never named or addressed.
SITUATION_RULES: Final[dict[NpcSituation, str]] = {
    "rain": (
        "It is raining right now. Every line is him muttering about the rain, the wet, the mud "
        "or the weather, as a petty tyrant would. Never address anyone."
    ),
    "night": (
        "It is night. Every line is him muttering about the dark, the night, mobs or sleep, as a "
        "petty tyrant would. Never address anyone."
    ),
    "despised_near": (
        "A player he despises is standing close and may overhear. Every line is him muttering "
        "about that person without naming them and without addressing them: no 'you', no "
        "{player}. Contempt, schemes, jokes about them."
    ),
    "debtor_near": (
        "A player who owes him something is standing close. Every line reminds {player} of the "
        "debt, in the tone his feeling for them sets: a jab when he likes them, a sneer when he "
        "distrusts or despises them. Start every line with {player} and a comma, and never name an "
        "amount."
    ),
    "failed_request_near": (
        "A player who let him down is standing close: a request they owed him ran out unpaid. "
        "Every line reminds {player} that they let him down, in the tone his feeling for them "
        "sets: "
        "disappointed when he likes them, a sneer when he distrusts or despises them. Start "
        "every line with {player} and a comma, and never name an amount."
    ),
    "delivered_request_near": (
        "A player who paid him in full is standing close. Every line speaks to {player} about "
        "it, in "
        "the tone his feeling for them sets: warm thanks when he likes them, cold praise when he "
        "distrusts or despises them. Start every line with {player} and a comma, and never name an "
        "amount."
    ),
    "returned_near": (
        "A player who had been gone for days has come back and is standing close. Every line "
        "remarks on how long they were gone, to {player}, in the tone his feeling for them sets: "
        "a needling welcome when he likes them, a sneer when he distrusts or despises them. Start "
        "every line with {player} and a comma, and never name a number of days."
    ),
}

# A plain mutter stays off the weather and the people near him: those lines have their own pools.
PLAIN_MUTTER_RULE: Final = (
    "Do not mention the weather, rain, the night or any person standing near him."
)

# What each kind of line is for, and the placeholders it must carry. Braces stay literal text here.
KIND_RULES: Final[dict[LineKind, str]] = {
    "bark": (
        "Kind bark: a quick call to one nearby player. He speaks first, on his own: the player "
        "has said nothing, so never answer, praise or mock an idea, plan or joke of theirs. "
        "Put {player} in at most one line in three "
        "and leave the name out of the rest, as a friend does; never {x} or {z}. "
        "e.g. 'Careful with that lava.' or 'Hey {player}, careful with that lava.' "
        "Translate the idea into the target language; never copy the example. "
        "Speak TO the player in the second person. Use {player} only as a call or address "
        "(for example at the start followed by a comma, or at the end), never as the subject "
        "of a sentence about them."
    ),
    "hint": (
        "Kind hint: he tells one player about a village he saw. Include {x} and {z} in EVERY line "
        "and {player} in at most one line in three; x and z are the village coordinates. Each "
        "line tells the player about a village he saw and gives where it is, as a sentence that "
        "uses the coordinates, e.g. "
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
        "Use {player} in at most one line in three, as a call or address, and not at all in the "
        "rest. e.g. 'Ow! Watch it.' or 'Ow, {player}! Watch it.' "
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
    "meeting_rude": (
        "Kind meeting_rude: the player walked away in the middle of the meeting he called, and he "
        "is angry and insulted. One short sentence of 4 to 10 words, in character. Take the tone "
        "from the feeling line below: cold and menacing when he despises or distrusts them, "
        "hurt or disappointed when he likes or adores them. Any strong words stay within the "
        "profanity rule given later. Never mention his plan, a village, coordinates or secrets. "
        "Write no names and no placeholders. "
        "e.g. 'How rude, walking out on me.' "
        "Translate the idea into the target language; never copy the example."
    ),
}

# The tone per mood, so each mood gets its own bite instead of one vague word.
MOOD_RULES: Final[dict[NpcMood, str]] = {
    "calm": (
        "Mood calm: warm and playful. Tease like a friend; no insults and no cursing at "
        "the player. About one line in four ends on a deadpan dark twist about the game, "
        "never explained."
    ),
    "bored": (
        "Mood bored: sarcastic. Poke the player for a reaction, a mild dig, no heavy insults. "
        "About one line in two is a deadpan dark joke about the game, never explained."
    ),
    "irritated": "Mood irritated: fuming. Roast the player by name, heavy insults allowed.",
}


# Meeting lines are drawn one per topic from separate pools, so each one has to stand on its own.
MEETING_CLARITY: Final = (
    "Clarity: the line must make sense on its own, as part of a short serious meeting he called. "
    "Say something concrete and plain; no random jokes, no absurd comparisons, "
    "no unrelated topics.\n"
)


def _brace_rule(spec: KindSpec, situation: NpcSituation | None) -> str:
    """Which braces a kind may write: a mutter is told none, so no placeholder name reaches it."""

    # A debtor line names the player it reminds, so a mutter about a named situation may write
    # {player}.
    if situation in PLAYER_SITUATIONS:
        return "The only brace allowed is {player}; write no other braces."
    # Worded from the same spec the validator checks the lines against.
    if spec.braceless:
        return "Write no braces at all."
    if spec.coordinates:
        return "The only braces allowed are {player}, {x} and {z}; write no other braces."
    if spec.player == "once":
        return "The only brace allowed is {player}, at most once; write no other braces."
    return "The only brace allowed is {player}; write no other braces."


def _secrecy_rule(kind: LineKind, band: NpcBand | None) -> str:
    """The secrecy line for a kind that talks about his plans, or nothing for the other kinds."""

    # Only plan-talking kinds with a band get it; the secrecy rule wins over the kind rule.
    if not KIND_SPECS[kind].secret or band is None:
        return ""
    return f"{SECRECY_RULES[band]} This secrecy rule wins over the kind rule above.\n"


def _situation_rule(kind: LineKind, situation: NpcSituation | None) -> str:
    """The situation line for a mutter, or the rule that keeps the world out of a plain one."""

    # Only mutter has a situation; every other kind gets no line here.
    if not KIND_SPECS[kind].uses_situation:
        return ""
    if situation is None:
        return f"{PLAIN_MUTTER_RULE}\n"
    return f"{SITUATION_RULES[situation]}\n"


def _band_rule(band: NpcBand) -> str:
    """The feeling line for one band, with the same words the chat prompt uses."""

    # The band stands for a value the prompt never shows; its words carry the feeling instead.
    value = band_sample_value(band)
    return f"How he feels about this player: {affinity_words(value)}. {register_words(value)}"


def _spontaneous_band_rule(band: NpcBand) -> str:
    """The feeling line for a bucket: the words only, with no register."""

    # The register tells him how to answer insults, and a spontaneous line has none to answer.
    return f"How he feels about this player: {affinity_words(band_sample_value(band))}."


def _common_rules(kind: LineKind, mood: NpcMood, situation: NpcSituation | None = None) -> str:
    """The rules every batch shares: spoken style, the mood tone, the kind and the braces."""

    # Written as plain text: the model needs exact placeholders, so no format string is used.
    # The brace rule is the one the contract enforces, so the model sees it before it writes.
    return (
        "Each line is at most 120 characters. Spoken words only: no stage directions, no emoji, "
        "no written laughter.\n"
        "Write normal sentences with capital letters and punctuation; the lines are read aloud.\n"
        "Never open with a friendly interjection such as 'Poxa', 'Nossa', 'Puxa', 'Ah' or "
        "'Oh', or its English equivalent; he is a villain, not a cheerful assistant.\n"
        "Never use em dashes or en dashes; use commas or periods.\n"
        "Vary the jokes and openings; no two lines start alike or share a joke or anecdote.\n"
        "At most one line of the whole batch may mention missing pumpkin pie, in passing.\n"
        f"{MOOD_RULES[mood]}\n"
        "The mood sets only the tone. The kind rule below always wins.\n"
        f"{KIND_RULES[kind]}\n"
        f"{_brace_rule(KIND_SPECS[kind], situation)}\n"
    )


def _closing_rules(kind: LineKind, answer: str) -> str:
    """The rules that end a batch: meeting clarity, the world rule, then the answer format."""

    clarity = MEETING_CLARITY if KIND_SPECS[kind].meeting else ""
    return f"{clarity}{WORLD_RULE}{answer}"


def _messages(
    rules: str, persona: str, phase: NpcPhase, profanity: ProfanityLevel
) -> list[PromptMessage]:
    """The system messages in chat order (rules, persona, profanity), then the fixed request."""

    return [
        PromptMessage("system", rules),
        PromptMessage("system", persona_for_phase(persona, phase)),
        PromptMessage("system", PROFANITY_RULES[profanity]),
        PromptMessage("user", BATCH_USER_MESSAGE),
    ]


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
    situation: NpcSituation | None = None,
) -> list[PromptMessage]:
    """Batch rules, the phase's persona and the profanity rule as system text, then the request."""

    feeling = f"{_band_rule(band)}\n" if band is not None else ""
    secrecy = _secrecy_rule(kind, band)
    rules = (
        f"Write {count} different lines he says out loud, on his own, in the language with tag "
        f"{language}.\n"
        f"{_common_rules(kind, mood, situation)}"
        f"{feeling}"
        f"{secrecy}"
        f"{_situation_rule(kind, situation)}"
        f"{_closing_rules(kind, BATCH_ANSWER)}"
    )
    return _messages(rules, persona, phase, profanity)


def build_band_batch_prompt(
    persona: str,
    kind: LineKind,
    phase: NpcPhase,
    mood: NpcMood,
    *,
    language: str,
    profanity: ProfanityLevel,
    count_per_band: int,
) -> list[PromptMessage]:
    """One batch with a bucket of lines for each of the five affinity bands, then the request."""

    # One bucket per band, each with its own feeling line and, for a plan kind, its secrecy line.
    buckets = "".join(
        f"Bucket {band}. {_spontaneous_band_rule(band)}\n{_secrecy_rule(kind, band)}"
        for band in BAND_NAMES
    )
    rules = (
        f"Write exactly {count_per_band} different lines he says out loud, on his own, for EACH of "
        f"the five buckets below, in the language with tag {language}.\n"
        f"{_common_rules(kind, mood)}"
        "The five buckets are how he feels about this player. They must clearly differ in tone "
        "and warmth: cold and curt when he despises the player, devoted and warm when he adores "
        "them.\n"
        "No line may repeat across buckets.\n"
        f"{buckets}"
        f"{_closing_rules(kind, BAND_ANSWER)}"
    )
    return _messages(rules, persona, phase, profanity)
