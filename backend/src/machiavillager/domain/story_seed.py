"""The dice of a world's story. Code picks the ingredients so every world tells a different tale;
the model only writes the details. Pure: the random source is passed in."""

import random
from typing import Final

# One slot per line of his secret story: its label and what the dice may pick for it.
SLOTS: Final[dict[str, tuple[str, ...]]] = {
    "Wound": (
        "a village that laughed at his first speech",
        "a childhood nickname he never outlived",
        "a market guild that passed him over for a title",
        "a trader who cheated him of his first emerald",
        "a mentor who left without a goodbye",
        "a harvest festival where nobody clapped",
        "a witch who foretold he would be forgotten",
        "being the last one picked for every team",
    ),
    "Proof": (
        "that order beats kindness",
        "that he was always the cleverest in the room",
        "that everyone secretly wants a ruler",
        "that his name will outlive every village",
        "that a small man can own a big map",
        "that those who laughed were wrong",
    ),
    "Rival": (
        "a smug mayor of a richer village",
        "a bard who mocks him in songs",
        "a famous builder whose towers he envies",
        "a merchant who sells cheaper than he taxes",
        "an old king in exile who still has fans",
        "a cheerful farmer everyone likes more than him",
    ),
    "Quirk": (
        "counts everything in sevens",
        "speaks of himself in the plural",
        "keeps a ledger of every slight",
        "hums when he plots",
        "names every tool he owns",
        "cannot resist a dramatic pause",
    ),
}

# The pool the recurring motifs are drawn from; each world keeps a few that return in his speech.
MOTIFS: Final[tuple[str, ...]] = (
    "emeralds", "bread", "mirrors", "stairs", "crowns", "the number seven", "weather",
    "ink", "bells", "statues", "pigeons", "salt",
)  # fmt: skip
MOTIF_COUNT: Final = 3
MOTIFS_LABEL: Final = "Motifs"


def roll_ingredients(rng: random.Random) -> dict[str, str]:
    """One pick per slot, and a few motifs, keyed by the label of the line they will fill."""

    picks = {label: rng.choice(options) for label, options in SLOTS.items()}
    picks[MOTIFS_LABEL] = ", ".join(rng.sample(MOTIFS, MOTIF_COUNT))
    return picks
