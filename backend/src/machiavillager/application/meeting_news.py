"""The news he can bring to a meeting: a few real events from the chronicle, picked at random."""

import random
from typing import Final

from machiavillager.domain.story import CHRONICLE_SEPARATOR

# Few enough that the talk stays on one or two of them, never a roll call.
NEWS_COUNT: Final = 2
# Some talks must carry one piece of news and some may; the draw keeps him from always or never.
NEWS_REQUIRED_ODDS: Final = 0.6
NEWS_HEADER: Final = (
    "News from his empire lately, real events, oldest first. {rule} He never lists them and never "
    "invents more:"
)
NEWS_RULES: Final = {
    True: (
        "He MUST work exactly ONE of them into the talk, as something he just heard or did, in "
        "a line after the greeting, never in the greeting itself."
    ),
    False: (
        "He may bring up AT MOST one, as something he heard or did, in his own words, never in "
        "the greeting."
    ),
}


def news_facts(chronicle: list[tuple[int, str]], rng: random.Random | None = None) -> list[str]:
    """The header and up to NEWS_COUNT events drawn from the chronicle; empty when it is empty."""

    events = [
        (day, event)
        for day, text in chronicle
        for event in text.split(CHRONICLE_SEPARATOR)
        if event
    ]
    if not events:
        return []

    # A different draw each talk, so the same few events do not come back every time.
    rng = rng or random.Random()
    picked = rng.sample(events, min(NEWS_COUNT, len(events)))
    required = rng.random() < NEWS_REQUIRED_ODDS
    header = NEWS_HEADER.format(rule=NEWS_RULES[required])
    return [header, *(f"- day {day}: {event}" for day, event in sorted(picked))]
