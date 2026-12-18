"""Asks the mod to track a request the player owes him: the one way a request reaches the game."""

import logging
from typing import Final

from machiavillager.application.ports import BridgeUnavailable, GameBridge
from machiavillager.domain.protocol import PROTOCOL_VERSION, TrackDebtAction, TrackDebtArgs
from machiavillager.domain.protocol.common import ItemId
from machiavillager.domain.protocol.statuses import Succeeded

logger = logging.getLogger(__name__)

# The mod looks the player up and answers at once, so a debt gets a short wait.
TRACK_TIMEOUT_MS: Final = 5_000
# The reason when the game gave none: no mod, a failure, or no answer in time.
NOT_TRACKED: Final = "unavailable"


async def track_debt(
    bridge: GameBridge,
    request_id: str,
    goal_id: int,
    player_name: str,
    item: ItemId,
    amount: int,
    days: int,
) -> str | None:
    """Ask the mod to track the request. Never raises: None once tracked, else the reason."""

    try:
        action = TrackDebtAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=request_id,
            action="track_debt",
            args=TrackDebtArgs(
                goal_id=goal_id,
                player_name=player_name,
                item=item,
                amount=amount,
                days=days,
            ),
            timeout_ms=TRACK_TIMEOUT_MS,
        )
        status = await bridge.request(action)
    except BridgeUnavailable:
        logger.info("debt %d not sent: no mod is connected", goal_id)
        return NOT_TRACKED
    except Exception as error:
        # Type name only: the error text is kept out of the log, as for the other failures.
        logger.warning("debt %d failed: %s", goal_id, type(error).__name__)
        return NOT_TRACKED

    logger.info("debt %d finished: %s", goal_id, status.status)
    if isinstance(status, Succeeded):
        return None
    return getattr(status, "reason", None) or NOT_TRACKED
