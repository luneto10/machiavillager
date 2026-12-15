"""Turns the NPC's numbers and labels into words the model reads. Never returns numbers.

The model sees "you distrust them", never "affinity: 35", so it cannot leak the number to a player.
"""

from typing import Final

from machiavillager.domain.protocol.common import (
    MAX_RELATIONSHIP_SCORE,
    MIN_RELATIONSHIP_SCORE,
    ComeAnswer,
    NpcBand,
    NpcMood,
    NpcPhase,
    Stance,
)

# Each band is (highest value it covers, words). Checked in order; together they cover 0..100.
AFFINITY_BANDS: Final[tuple[tuple[int, str], ...]] = (
    (19, "you despise them"),
    (39, "you distrust them"),
    (59, "you are neutral toward them"),
    (79, "you like them"),
    (100, "you adore them"),
)
# The band names, in the same order as AFFINITY_BANDS, so the edges map to the names by position.
AFFINITY_BAND_NAMES: Final[tuple[NpcBand, ...]] = (
    "despised",
    "distrusted",
    "neutral",
    "liked",
    "adored",
)
# A representative affinity inside each band, so a prompt can name a band with the band's words.
BAND_SAMPLE_VALUES: Final[dict[NpcBand, int]] = {
    "despised": 10,
    "distrusted": 30,
    "neutral": 50,
    "liked": 70,
    "adored": 90,
}
# How he talks to a player at each affinity band, same edges as AFFINITY_BANDS.
REGISTER_BANDS: Final[tuple[tuple[int, str], ...]] = (
    (
        19,
        "Be openly rude to them: curse and insult them with strong words and no shame, "
        "refuse favors. "
        "Never call them a friend or a partner; if asked whether you hate them, answer coldly "
        "and honestly. If their last line is an apology or a kind word, stay cold but accept it "
        "a little and curse less.",
    ),
    (
        39,
        "Be firm and curt. A jab or a light curse is fine; no heavy insults yet. "
        "Do not call them a friend yet. If their last line is an apology, accept it grudgingly.",
    ),
    (
        59,
        "Take teasing as a joke. If they keep insulting you, say it annoys you and ask them to "
        "stop.",
    ),
    (
        79,
        "Take insults as jokes and tease back lightly. If it keeps going, say it stings and ask "
        "kindly. Never curse at them.",
    ),
    (
        100,
        "Treat them like family: laugh off insults and tease back warmly. If it keeps going, say "
        "it hurts and ask them to stop. Never curse at them.",
    ),
)
INDEPENDENCE_BANDS: Final[tuple[tuple[int, str], ...]] = (
    (24, "you still feel like their loyal partner"),
    (49, "you are getting restless"),
    (74, "you think for yourself now"),
    (100, "you answer to no one"),
)
PHASE_LABELS: Final[dict[NpcPhase, str]] = {
    "partner": "Partner",
    "seeds": "Seeds",
    "proposal": "Proposal",
    "regime": "Regime",
    "war": "War",
}
# Vanilla dimensions get their usual names; a modded one is shown by its id.
DIMENSION_NAMES: Final[dict[str, str]] = {
    "minecraft:overworld": "the Overworld",
    "minecraft:the_nether": "the Nether",
    "minecraft:the_end": "the End",
}
# Where the player stands on his plan, in words. The model never sees the stance as a value.
STANCE_WORDS: Final[dict[Stance, str]] = {
    "undecided": "has not decided",
    "ally": "is with him",
    "dissident": "refused him",
}
# What he does if the speaker asks him to come. The mod decided it; the model only says it.
COME_RULES: Final[dict[ComeAnswer, str]] = {
    "comes": "you go to them: agree in your own words and set come to true",
    "refuses": "you refuse: they should come to you",
    "other_dimension": (
        "you never cross a portal for anyone: refuse, name your dimension and write {x}, {y} "
        "and {z} so they can come to you"
    ),
    "just_came": "you just went to them: say you were just there and they should wait a bit",
}
# The model writes these where his coordinates go and the backend fills them in, so the digits are
# exact and never spelled out. He picks the words around them, so the line sounds like his own.
COORDINATE_PLACEHOLDERS: Final = ("{x}", "{y}", "{z}")
MOOD_LABELS: Final[dict[NpcMood, str]] = {
    "calm": "calm",
    "bored": "bored",
    "irritated": "irritated",
}


def band_sample_value(band: NpcBand) -> int:
    """A value inside one affinity band, for prompts that name the band instead of a number."""

    # The mapping covers every NpcBand value; a missing key means the contract grew first.
    return BAND_SAMPLE_VALUES[band]


def affinity_words(value: int) -> str:
    """Describe how much he likes one player, in words."""

    # Affinity uses the shared 0..100 scale; anything outside it is a bug upstream, not a band.
    return _band_words(value, AFFINITY_BANDS)


def band_for_affinity(value: int) -> NpcBand:
    """The affinity band of one value: the same edges as the affinity words."""

    # Checked first, so a wrong number never silently gets a band.
    _check_score(value)

    # The first band whose upper bound covers the value, as _band_words does for the words.
    for (upper_bound, _), band in zip(AFFINITY_BANDS, AFFINITY_BAND_NAMES, strict=True):
        if value <= upper_bound:
            return band
    raise AssertionError("bands do not cover the score range")


def secrecy_band(affinity: int, stance: Stance | None) -> NpcBand:
    """The band whose secrecy rule applies: an ally hears the plan, a dissident hears none of it."""

    # The stance decides only when it is known and not undecided; otherwise feelings decide.
    if stance == "ally":
        return "adored"
    if stance == "dissident":
        return "despised"
    return band_for_affinity(affinity)


def stance_words(stance: Stance) -> str:
    """Tell where the player stands on his plan, in words."""

    # The mapping covers every Stance value; a missing key means the contract grew first.
    return STANCE_WORDS[stance]


def register_words(value: int) -> str:
    """Tell him how to talk to one player, given his affinity for them."""

    # Same edges as affinity, so the register always matches the word for how he feels.
    return _band_words(value, REGISTER_BANDS)


def independence_words(value: int) -> str:
    """Describe how far he has drifted from his loyal partner role, in words."""

    # Same scale and same lookup as affinity, with its own band wording.
    return _band_words(value, INDEPENDENCE_BANDS)


def phase_words(phase: NpcPhase) -> str:
    """Name the phase of his plan as a short label."""

    # The mapping covers every Literal value; a missing key means the contract grew first.
    return PHASE_LABELS[phase]


def dimension_words(dimension: str) -> str:
    """Name the dimension he is in."""

    # A modded dimension has no usual name, so its id is shown as is.
    return DIMENSION_NAMES.get(dimension, dimension)


def coordinate_values(x: int, y: int, z: int) -> dict[str, str]:
    """Each coordinate placeholder and the digits that replace it in his line."""

    # Coordinates are the one number he may state: players need them to find him.
    return dict(zip(COORDINATE_PLACEHOLDERS, (str(x), str(y), str(z)), strict=True))


def come_words(answer: ComeAnswer) -> str:
    """Tell him what to do if the speaker asks him to come."""

    # The mapping covers every Literal value; a missing key means the contract grew first.
    return COME_RULES[answer]


def mood_words(mood: NpcMood) -> str:
    """Name his current mood as a short label."""

    # Lowercase on purpose: the state block reads as "Mood: irritated".
    return MOOD_LABELS[mood]


def _check_score(value: int) -> None:
    """Refuse a score outside the shared 0..100 scale."""

    if not MIN_RELATIONSHIP_SCORE <= value <= MAX_RELATIONSHIP_SCORE:
        raise ValueError(f"score must be {MIN_RELATIONSHIP_SCORE}..{MAX_RELATIONSHIP_SCORE}")


def _band_words(value: int, bands: tuple[tuple[int, str], ...]) -> str:
    """Return the words of the first band whose upper bound covers the value."""

    # Reject out-of-range input before the lookup, so a wrong number never silently gets a band.
    _check_score(value)

    # Bands are ordered by upper bound, so the first match is the right one.
    for upper_bound, words in bands:
        if value <= upper_bound:
            return words

    # Unreachable while the last band ends at MAX_RELATIONSHIP_SCORE; kept so a gap fails loudly.
    raise AssertionError("bands do not cover the score range")
