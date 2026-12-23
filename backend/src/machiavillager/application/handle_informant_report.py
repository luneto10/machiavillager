"""Keeps what the informant overheard as hearsay about that player, for later prompts."""

import hashlib
from collections.abc import Callable
from typing import Final

from machiavillager.application.ports import MemoryStore
from machiavillager.domain.protocol import InformantReportEvent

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
    ) -> None:
        self._memories = memories
        # Told after a report is kept, so the Black Book can count it; a report has no phase.
        self._on_activity = on_activity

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
