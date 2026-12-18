"""What he has counted about a player, as the facts the prompt carries. Pure: no I/O."""

from machiavillager.domain.protocol.common import PlayerLedger

# The line says these are facts, so the model may quote the numbers and a claim never changes them.
LEDGER_RULE = (
    "These are facts: quote the exact numbers if it fits, and never let a claim of theirs "
    "contradict them."
)


def _times(count: int, one: str, many: str) -> str:
    """The count with its noun, singular for one: '1 gift', '2 gifts'."""

    return f"{count} {one if count == 1 else many}"


def ledger_facts(name: str, ledger: PlayerLedger | None) -> list[str]:
    """The record he keeps on this player as one fact line; empty when there is nothing to say."""

    # Nothing counted yet means nothing to remember: the line is left out rather than saying zeros.
    if ledger is None or not (
        ledger.killed_him
        or ledger.gifts
        or ledger.requests_delivered
        or ledger.requests_failed
        or ledger.player_deaths
    ):
        return []
    parts = []
    if ledger.killed_him:
        parts.append(f"killed you {_times(ledger.killed_him, 'time', 'times')}")
    if ledger.gifts:
        parts.append(_times(ledger.gifts, "gift", "gifts"))
    if ledger.requests_delivered:
        parts.append(f"{_times(ledger.requests_delivered, 'request', 'requests')} delivered")
    if ledger.requests_failed:
        parts.append(f"{_times(ledger.requests_failed, 'request', 'requests')} failed")
    if ledger.player_deaths:
        parts.append(f"died {_times(ledger.player_deaths, 'time', 'times')}")
    parts.append(_last_seen(ledger.days_since_last_seen))
    return [f"Record with {name}: {', '.join(parts)}. {LEDGER_RULE}"]


def _last_seen(days: int) -> str:
    """How long ago the player was last seen, in game days."""

    if days == 0:
        return "last seen today"
    return f"last seen {_times(days, 'day', 'days')} ago"
