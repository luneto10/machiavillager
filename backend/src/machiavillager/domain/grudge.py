"""How he holds a grudge against one player: insults add up, he sulks, and apologies win him back.

Pure: the caller passes the time and what the line was, and gets back the new grudge and a reaction.
"""

from dataclasses import dataclass, replace
from typing import Final, Literal

# Rude lines count only inside this many seconds, so an old insult stops mattering.
IRRITATION_WINDOW_SECONDS: Final = 600
# A sulk ends by itself after this long without a rude line from that player.
SULK_SECONDS: Final = 600
# Two apologies closer than this together count as one, so begging has to be spaced out.
APOLOGY_GAP_SECONDS: Final = 20
APOLOGIES_TO_FORGIVE: Final = 2
# Rude lines in the window that make him sulk; adored players need more.
SULK_AT: Final = 4
SULK_AT_ADORED: Final = 6

Reaction = Literal["normal", "stop_it", "cold", "last_word", "silent", "forgive"]

# The reaction for each count below the sulk line; a count with no entry is answered with no hint.
LADDER: Final[dict[int, Reaction]] = {2: "stop_it", 3: "cold"}


@dataclass(frozen=True)
class Grudge:
    """What he remembers about one player's rude lines, sulking and apologies."""

    rude_times: tuple[float, ...] = ()
    sulking_since: float | None = None
    apologies: int = 0
    last_apology_at: float | None = None
    last_rude_at: float | None = None


def react(
    grudge: Grudge,
    *,
    rude: bool,
    apology: bool,
    now: float,
    sulk_at: int,
) -> tuple[Grudge, Reaction]:
    """Take one line from a player: the new grudge, and how he answers (or that he stays silent)."""

    if grudge.sulking_since is not None:
        if not _sulk_has_ended(grudge, now):
            return _while_sulking(grudge, rude=rude, apology=apology, now=now)
        # The sulk ended on its own, so this line starts from a clean grudge.
        grudge = Grudge()
    return _insulted(grudge, rude=rude, now=now, sulk_at=sulk_at)


def is_sulking(grudge: Grudge, now: float) -> bool:
    """Whether he is still sulking at this player now."""

    return grudge.sulking_since is not None and not _sulk_has_ended(grudge, now)


def _sulk_has_ended(grudge: Grudge, now: float) -> bool:
    return grudge.last_rude_at is not None and now - grudge.last_rude_at >= SULK_SECONDS


def _while_sulking(
    grudge: Grudge, *, rude: bool, apology: bool, now: float
) -> tuple[Grudge, Reaction]:
    # Another insult keeps the sulk going and restarts its clock.
    if rude:
        return replace(grudge, last_rude_at=now), "silent"
    if not apology:
        return grudge, "silent"

    # An apology sent too soon after the last counted one is ignored, so begging is spaced out.
    if grudge.last_apology_at is not None and now - grudge.last_apology_at < APOLOGY_GAP_SECONDS:
        return grudge, "silent"

    apologies = grudge.apologies + 1
    if apologies >= APOLOGIES_TO_FORGIVE:
        return Grudge(), "forgive"
    return replace(grudge, apologies=apologies, last_apology_at=now), "silent"


def _insulted(grudge: Grudge, *, rude: bool, now: float, sulk_at: int) -> tuple[Grudge, Reaction]:
    if not rude:
        return grudge, "normal"

    # The count includes this line, so the first insult is a count of one.
    rude_times = tuple(
        time for time in grudge.rude_times if now - time < IRRITATION_WINDOW_SECONDS
    ) + (now,)
    count = len(rude_times)
    updated = replace(grudge, rude_times=rude_times, last_rude_at=now)

    if count >= sulk_at:
        sulking = replace(updated, sulking_since=now, apologies=0, last_apology_at=None)
        return sulking, "last_word"
    return updated, LADDER.get(count, "normal")
