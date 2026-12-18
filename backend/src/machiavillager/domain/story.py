"""The rules of what he calls a player and what he keeps of the game's story. Pure: no I/O."""

from typing import Final

# An epithet is a short name he gives the player for what they did, such as "the Bread Thief".
EPITHET_MIN_WORDS: Final = 2
EPITHET_MAX_WORDS: Final = 5
# The moments he never forgets about one player: few enough to always fit in the prompt.
MAX_MOMENTS: Final = 6
MAX_MOMENT_LENGTH: Final = 160
# The chronicle keeps one entry per game day; a day holds this many characters at most.
CHRONICLE_DAY_LENGTH: Final = 240
CHRONICLE_SEPARATOR: Final = "; "
# The newest days the prompt reads, and the characters that block may take.
CHRONICLE_DAYS: Final = 12
CHRONICLE_PROMPT_CHARS: Final = 2000


def epithet_fits(text: str) -> bool:
    """Whether the epithet has between two and five words."""

    return EPITHET_MIN_WORDS <= len(text.split()) <= EPITHET_MAX_WORDS


def chronicle_with(day_text: str | None, line: str) -> str | None:
    """The day's text with one more line joined on, or None when it would pass the day's length."""

    joined = line if not day_text else f"{day_text}{CHRONICLE_SEPARATOR}{line}"
    return joined if len(joined) <= CHRONICLE_DAY_LENGTH else None
