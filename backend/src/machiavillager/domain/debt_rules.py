"""The rules of a request for items: how many days it runs, and the words for each item."""

import math
from typing import Final

from machiavillager.domain.protocol.common import MAX_DEBT_DAYS, MIN_DEBT_DAYS, DebtItem

# One day for every ten items: a small request is quick, and a full stack of 64 gets seven days.
AMOUNT_PER_DAY: Final = 10

# The words the lines and the chat use for an item, in the plural the sentences need.
ITEM_WORDS: Final[dict[DebtItem, str]] = {
    "emerald": "emeralds",
    "bread": "bread",
    "wheat": "wheat",
    "iron_ingot": "iron ingots",
    "gold_ingot": "gold ingots",
    "coal": "coal",
    "diamond": "diamonds",
    "cooked_beef": "cooked beef",
}


def request_days(amount: int, days: int | None) -> int:
    """The days a request runs: the days given, or one per ten items. Kept to 1-7."""

    chosen = math.ceil(amount / AMOUNT_PER_DAY) if days is None else days
    return min(max(chosen, MIN_DEBT_DAYS), MAX_DEBT_DAYS)


def due_text(days_left: int) -> str:
    """How long is left before a request runs out, in the words the goal line uses."""

    if days_left <= 0:
        return "due today"
    if days_left == 1:
        return "due in 1 day"
    return f"due in {days_left} days"
