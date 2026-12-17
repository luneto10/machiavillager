"""Asks the mod what he can see for one chat line, and returns the facts it found. Never raises."""

import asyncio
import logging
import time
from typing import Final

from machiavillager.application.ports import GameBridge
from machiavillager.domain.perception import Need
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    QueryAction,
    QueryArgs,
    QueryItem,
    Succeeded,
)
from machiavillager.domain.protocol.common import MAX_FACTS, without_none

logger = logging.getLogger(__name__)

# The mod answers within this, or reports its own timeout; the wait below is only the backstop.
QUERY_TIMEOUT_MS: Final = 1500
QUERY_WAIT_SECONDS: Final = 1.8


def query_action(needs: tuple[Need, ...], request_id: str) -> QueryAction:
    """Build the query action that asks the mod for each need, in order."""

    # An absent arg is left out, not sent as null: the contract refuses an explicit null.
    items = [QueryItem(**without_none(kind=need.kind, arg=need.arg)) for need in needs]
    return QueryAction(
        v=PROTOCOL_VERSION,
        type="action",
        request_id=request_id,
        action="query",
        args=QueryArgs(queries=items),
        timeout_ms=QUERY_TIMEOUT_MS,
    )


def _elapsed_ms(started: float) -> int:
    return round((time.perf_counter() - started) * 1000)


async def gather_facts(
    bridge: GameBridge,
    needs: tuple[Need, ...],
    request_id: str,
) -> list[str]:
    """The facts the mod saw for these needs. Empty on any failure: the reply still goes out."""

    action = query_action(needs, request_id)
    started = time.perf_counter()
    try:
        async with asyncio.timeout(QUERY_WAIT_SECONDS):
            status = await bridge.request(action)
    except Exception as error:
        # Type name only: the error text stays out of the log, as for the other failures.
        logger.info(
            "query %s not answered: %s, %d ms",
            request_id,
            type(error).__name__,
            _elapsed_ms(started),
        )
        return []

    if not isinstance(status, Succeeded):
        logger.info("query %s finished: %s", request_id, status.status)
        return []

    facts = list(status.facts or [])[:MAX_FACTS]
    logger.info("query %s finished: %d facts, %d ms", request_id, len(facts), _elapsed_ms(started))
    return facts
