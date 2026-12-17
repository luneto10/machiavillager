"""Small-talk topics from his daily village life, so the same one does not come back soon."""

from collections.abc import Sequence
from typing import Final

# Each one is a phrase that reads after "On his mind today:"; the prompt builder adds that lead-in.
TOPICS: Final[tuple[str, ...]] = (
    "the bread rationing he decreed that nobody respects",
    "a chicken that keeps escaping his census",
    "his feud with the iron golem over who gets to stand where",
    "a village anthem he is writing, stuck on the second line for a week",
    "the well water he plans to nationalize, starting tomorrow",
    "the farmer who sells carrots below the official price",
    "a cat he pretends not to like and feeds every evening",
    "the grand statue of himself that the villagers keep not finishing",
    "the tax on gossip he will collect from the bakery first",
    "the goat that head-butted him and is still not on the census",
    "a cellar door he has decided not to open yet",
    "the council vote on his bakery, which he will never forget",
    "the lectern he commissioned that is too tall for anyone to read",
    "a seating chart for the village square that nobody asked for",
    "the emerald reserve he counts every night and never spends",
    "the market sign that spells his name wrong",
    "a rooster that crows at the wrong hour and needs manners",
    "the new flag with a bread loaf on it that nobody has saluted",
    "the bell tower he wants repainted in a color fit for a man of his rank",
    "the mayor's cart that blocks the road and will be seized, eventually",
    "a rumor that he sleeps on a bed of emeralds, which is almost true",
    "the fishermen's quota he means to halve by Thursday",
    "the lantern posts that were lit late and will be investigated",
    "the pet name he gave the baker, which the baker refuses to accept",
    "the nap he was denied by a noisy cart and will never forgive",
    "a ministry post he is offering to the chicken, to test its loyalty",
    "the golem's new patrol schedule, which he suspects is a plot against him",
    "the mushroom soup recipe he has decided is state property",
    "his promise to build a grand library, which will hold one book",
    "a suspicious silence from the librarian, which he takes personally",
)
# The last this many topics offered to one player are skipped, so small talk stays fresh.
NO_REPEAT_WINDOW: Final = 8


def pick_topic(recent: Sequence[str], roll: float) -> str:
    """Pick a topic not in recent; roll in [0, 1) chooses among the ones left."""

    candidates = [topic for topic in TOPICS if topic not in recent]

    # Only reached when every topic is recent, so the list still gives him something to say.
    if not candidates:
        candidates = list(TOPICS)

    return candidates[int(roll * len(candidates))]
