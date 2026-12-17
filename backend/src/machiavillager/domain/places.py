"""Keeps real coordinates away from the model: facts carry a token, the code restores numbers."""

import re
from typing import Final

# A village or structure is "x=-1569 z=-334"; an ore is "at 120 12 -34". Distances never match.
_PLACE: Final = re.compile(r"x=(-?\d+) z=(-?\d+)|(?<=at )(-?\d+) (-?\d+) (-?\d+)")
_TOKEN: Final = re.compile(r"\{place\d+\}")


def mask_places(
    facts: list[str], places: dict[str, str] | None = None
) -> tuple[list[str], dict[str, str]]:
    """Swap each place in the facts for a token; return the facts and what each token stands for.

    A dict passed in keeps growing, so tokens stay unique across several calls in one reply.
    """

    # The caller's dict is filled in place: the numbering continues from what it already holds.
    table: dict[str, str] = {} if places is None else places

    def swap(match: re.Match[str]) -> str:
        token = f"{{place{len(table) + 1}}}"
        # The numbers are joined as he would write them aloud, so the filled line reads naturally.
        table[token] = ", ".join(group for group in match.groups() if group is not None)
        return token

    return [_PLACE.sub(swap, fact) for fact in facts], table


def fill_places(lines: list[str], places: dict[str, str]) -> list[str]:
    """Put the real numbers where the model wrote a token; a token with no place is dropped."""

    filled = []
    for line in lines:
        for token, numbers in places.items():
            line = line.replace(token, numbers)
        # A token the model made up would be spoken as text, so it never stays.
        filled.append(_TOKEN.sub("", line).strip())
    return [line for line in filled if line]
