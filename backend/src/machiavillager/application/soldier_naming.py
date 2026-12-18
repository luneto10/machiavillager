"""Gives each new soldier a name the model invents, once, right after the mod recruits it."""

import logging
from collections.abc import Callable
from typing import Final

from machiavillager.application.ports import BridgeUnavailable, GameBridge, SoldierNamer
from machiavillager.application.soldier_name_prompt import clean_soldier_name, soldier_name_prompt
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    NameSoldierAction,
    NameSoldierArgs,
    SoldierRecruitedEvent,
)

logger = logging.getLogger(__name__)

# The mod applies the name at once, so a short wait keeps a silent mod from holding the task.
NAME_TIMEOUT_MS: Final = 5_000
# Names given this session, sent back to the model so two soldiers do not share one.
TAKEN_KEPT: Final = 30


class HandleSoldierRecruited:
    """Asks the model for one name and sends name_soldier. Never raises."""

    def __init__(
        self,
        namer: SoldierNamer,
        bridge: GameBridge,
        new_request_id: Callable[[], str],
        *,
        language: Callable[[], str],
    ) -> None:
        self._namer = namer
        self._bridge = bridge
        self._new_request_id = new_request_id
        self._language = language
        self._taken: list[str] = []

    async def __call__(self, event: SoldierRecruitedEvent) -> None:
        messages = soldier_name_prompt(event.data.rank, self._taken, language=self._language())
        raw = await self._namer.write_name(messages)
        name = None if raw is None else clean_soldier_name(raw)
        # No name is fine: the mod already gave the soldier one of its own.
        if name is None:
            logger.info("soldier %s: no name written", event.data.soldier_uuid)
            return

        action = NameSoldierAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=self._new_request_id(),
            action="name_soldier",
            args=NameSoldierArgs(soldier_uuid=event.data.soldier_uuid, name=name),
            timeout_ms=NAME_TIMEOUT_MS,
        )
        try:
            await self._bridge.request(action)
        except BridgeUnavailable:
            logger.info("name_soldier %s not sent: no mod is connected", action.request_id)
            return
        self._taken = [*self._taken, name][-TAKEN_KEPT:]
