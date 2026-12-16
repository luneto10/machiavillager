"""The last step every background handler shares: send one action to the mod and log how it went."""

import logging

from machiavillager.application.ports import BridgeUnavailable, GameBridge
from machiavillager.domain.protocol import BackendAction, Succeeded

logger = logging.getLogger(__name__)


async def send_logged(bridge: GameBridge, action: BackendAction, label: str) -> Succeeded | None:
    """Send the action. The stored status, or None after logging why it was not stored."""

    try:
        status = await bridge.request(action)
    except BridgeUnavailable:
        logger.info("%s %s not sent: no mod is connected", label, action.request_id)
        return None

    # Only a stored delivery counts as sent; the mod falls back to its own lines on any other end.
    if not isinstance(status, Succeeded):
        logger.info("%s not stored: %s", action.action, status.status)
        return None
    return status
