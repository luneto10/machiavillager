"""Keeps what the informant overheard as hearsay, and tells the mod which way it leaned."""

import hashlib
from collections.abc import Callable
from typing import Final

from machiavillager.application.delivery import send_logged
from machiavillager.application.ports import GameBridge, MemoryStore, OverheardJudge
from machiavillager.domain.protocol import (
    MAX_TIMEOUT_MS,
    PROTOCOL_VERSION,
    DeliverOverheardVerdictAction,
    DeliverOverheardVerdictArgs,
    InformantReportData,
    InformantReportEvent,
)

# A name no player can have (it has a space), so the report is never mistaken for a player's claim.
INFORMANT: Final = "Your informant"
# The hearsay block reads "<source> said you <text>.", so the text completes that sentence.
HEARD_TEXT: Final = 'said: "{line}"'
# The note cap of the store is 200 characters; a chat line can be 256.
MAX_HEARD_LENGTH: Final = 180


class HandleInformantReport:
    """Stores each overheard line as claimed, with the informant as its source."""

    def __init__(
        self,
        memories: MemoryStore,
        *,
        on_activity: Callable[[str, str, str | None], None] | None = None,
        judge: OverheardJudge | None = None,
        bridge: GameBridge | None = None,
        new_request_id: Callable[[], str] | None = None,
    ) -> None:
        self._memories = memories
        # Told after a report is kept, so the Black Book can count it; a report has no phase.
        self._on_activity = on_activity
        # All three or none: without a model the words are kept and nobody is judged.
        self._judge = judge
        self._bridge = bridge
        self._new_request_id = new_request_id

    async def __call__(self, event: InformantReportEvent) -> None:
        data = event.data
        player = str(data.player_uuid)

        # Reports carry no day, so they are dated by the last day the mod reported.
        day = self._memories.last_day()

        for heard in data.lines:
            line = " ".join(heard.split())[:MAX_HEARD_LENGTH]
            if not line:
                continue
            if day is not None:
                self._memories.overhear(day, data.player_name, line)
            # The same words heard again replace the old note instead of filling the cap.
            digest = hashlib.sha1(line.encode("utf-8"), usedforsecurity=False).hexdigest()[:12]
            self._memories.remember(
                # One bucket per overheard player, so one talkative player cannot push out another.
                f"informant:{player}",
                f"report_{digest}",
                HEARD_TEXT.format(line=line),
                about=data.player_name,
                source=INFORMANT,
            )

        if self._on_activity is not None:
            self._on_activity(player, data.player_name, None)

        await self._send_verdict(data)

    async def _send_verdict(self, data: InformantReportData) -> None:
        """Ask which way the words leaned and tell the mod, unless they lean neither way."""

        if self._judge is None or self._bridge is None or self._new_request_id is None:
            return

        verdict = await self._judge.judge(list(data.lines))
        if verdict is None or verdict == "unsure":
            return

        action = DeliverOverheardVerdictAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=self._new_request_id(),
            action="deliver_overheard_verdict",
            args=DeliverOverheardVerdictArgs(player=data.player_uuid, verdict=verdict),
            timeout_ms=MAX_TIMEOUT_MS,
        )
        await send_logged(self._bridge, action, "overheard verdict")
