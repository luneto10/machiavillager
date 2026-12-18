"""Turns the NPC's numbers and labels into words the model reads. Never returns numbers.

The model sees "you distrust them", never "affinity: 35", so it cannot leak the number to a player.
"""

from collections.abc import Iterable
from dataclasses import dataclass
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


@dataclass(frozen=True)
class AffinityBand:
    """One band of how much he likes a player: every word the model reads about it, in one place."""

    name: NpcBand
    # The highest value the band covers. Bands are checked in order and together cover 0..100.
    upper_bound: int
    # A representative value inside the band, so a prompt can name the band with its words.
    sample_value: int
    words: str
    # How he talks to a player in this band.
    register: str
    # How much of his plans he gives away. The register only sets the tone, not the content.
    secrecy: str


AFFINITY_BANDS: Final[tuple[AffinityBand, ...]] = (
    AffinityBand(
        name="despised",
        upper_bound=19,
        sample_value=10,
        words="you despise them",
        register=(
            "Be openly rude to them: curse and insult them with strong words and no shame, "
            "refuse favors. "
            "Never call them a friend or a partner; if asked whether you hate them, answer coldly "
            "and honestly. If their last line is an apology or a kind word, stay cold but accept "
            "it a little and curse less."
        ),
        secrecy=(
            "Secrecy: he deflects and says plainly that his plans, debtors, grudges and opinions "
            "of others are none of their business."
        ),
    ),
    AffinityBand(
        name="distrusted",
        upper_bound=39,
        sample_value=30,
        words="you distrust them",
        register=(
            "Be firm and curt. A jab or a light curse is fine; no heavy insults yet. "
            "Do not call them a friend yet. If their last line is an apology, accept it grudgingly."
        ),
        secrecy=(
            "Secrecy: he changes the subject whenever his plans, debtors, grudges or opinions of "
            "others come up, and reveals nothing."
        ),
    ),
    AffinityBand(
        name="neutral",
        upper_bound=59,
        sample_value=50,
        words="you are neutral toward them",
        register=(
            "Take teasing as a joke. If they keep insulting you, say it annoys you and ask them to "
            "stop."
        ),
        secrecy=(
            "Secrecy: he hints and half-tells, with a wink, but never names a plan, debtor, grudge "
            "or opinion outright."
        ),
    ),
    AffinityBand(
        name="liked",
        upper_bound=79,
        sample_value=70,
        words="you like them",
        register=(
            "Take insults as jokes and tease back lightly. If it keeps going, say it stings and "
            "ask kindly. Never insult them."
        ),
        secrecy=(
            "Secrecy: he tells a little about his plans, debtors, grudges or opinions of others, "
            "and asks them to keep it quiet."
        ),
    ),
    AffinityBand(
        name="adored",
        upper_bound=100,
        sample_value=90,
        words="you adore them",
        register=(
            "Treat them like family: laugh off insults and tease back warmly. If it keeps going, "
            "say it hurts and ask them to stop. Never insult them."
        ),
        secrecy=(
            "Secrecy: he confides his plans, debtors, the council grudge and what he really thinks "
            "of others, plainly, as an accomplice."
        ),
    ),
)
# The band names in order, for code that files one thing per band (a pool, a bucket of lines).
BAND_NAMES: Final[tuple[NpcBand, ...]] = tuple(band.name for band in AFFINITY_BANDS)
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
    "dissident": "this player turned down his proposal",
}
# What he does if the speaker asks him to come. The mod decided it; the model only says it.
COME_RULES: Final[dict[ComeAnswer, str]] = {
    "comes": (
        "you go to them: agree in your own words, then call follow_me; its result is the truth"
    ),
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
MINUTES_PER_HOUR: Final = 60
MINUTES_PER_DAY: Final = 24 * MINUTES_PER_HOUR


def band_sample_value(band: NpcBand) -> int:
    """A value inside one affinity band, for prompts that name the band instead of a number."""

    return _band_named(band).sample_value


def affinity_words(value: int) -> str:
    """Describe how much he likes one player, in words."""

    # Affinity uses the shared 0..100 scale; anything outside it is a bug upstream, not a band.
    return _affinity_band(value).words


def band_for_affinity(value: int) -> NpcBand:
    """The affinity band of one value: the same edges as the affinity words."""

    return _affinity_band(value).name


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


def answered_ago_words(minutes: int) -> str:
    """Tell how long ago the player answered his proposal, in words."""

    if minutes == 0:
        return "just now"
    if minutes < MINUTES_PER_HOUR:
        return _ago(minutes, "minute")
    if minutes < MINUTES_PER_DAY:
        return _ago(minutes // MINUTES_PER_HOUR, "hour")
    return _ago(minutes // MINUTES_PER_DAY, "day")


def register_words(value: int) -> str:
    """Tell him how to talk to one player, given his affinity for them."""

    # The same band as the affinity words, so the register always matches how he feels.
    return _affinity_band(value).register


def independence_words(value: int) -> str:
    """Describe how far he has drifted from his loyal partner role, in words."""

    # Same scale and same lookup as affinity, with its own band wording.
    return _first_band(value, INDEPENDENCE_BANDS)


def phase_words(phase: NpcPhase) -> str:
    """Name the phase of his plan as a short label."""

    # The mapping covers every Literal value; a missing key means the contract grew first.
    return PHASE_LABELS[phase]


def dimension_words(dimension: str) -> str:
    """Name the dimension he is in."""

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

    # The contract values are already the lowercase words the state block reads: "Mood: irritated".
    return mood


def _ago(count: int, unit: str) -> str:
    """Say a count of one unit as 'N units ago', singular for one."""

    return f"{count} {unit}{'' if count == 1 else 's'} ago"


def _check_score(value: int) -> None:
    """Refuse a score outside the shared 0..100 scale."""

    if not MIN_RELATIONSHIP_SCORE <= value <= MAX_RELATIONSHIP_SCORE:
        raise ValueError(f"score must be {MIN_RELATIONSHIP_SCORE}..{MAX_RELATIONSHIP_SCORE}")


def _affinity_band(value: int) -> AffinityBand:
    """The affinity band that covers one value."""

    return _first_band(value, ((band.upper_bound, band) for band in AFFINITY_BANDS))


def _band_named(name: NpcBand) -> AffinityBand:
    """The affinity band with this name."""

    # Every NpcBand has a band; a missing one means the contract grew first.
    return next(band for band in AFFINITY_BANDS if band.name == name)


def _first_band[T](value: int, bands: Iterable[tuple[int, T]]) -> T:
    """Return what belongs to the first band whose upper bound covers the value."""

    # Reject out-of-range input before the lookup, so a wrong number never silently gets a band.
    _check_score(value)

    # Bands are ordered by upper bound, so the first match is the right one.
    for upper_bound, band in bands:
        if value <= upper_bound:
            return band

    # Unreachable while the last band ends at MAX_RELATIONSHIP_SCORE; kept so a gap fails loudly.
    raise AssertionError("bands do not cover the score range")
