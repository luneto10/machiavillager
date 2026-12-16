"""Ids the backend makes for the bridge.

Kept apart from requests.py: session.py imports events.py, which needs these ids, and requests.py
imports session.py, so putting them in requests.py would make an import cycle.
"""

import secrets
from typing import Final

REQUEST_ID_PREFIX: Final = "act_"
EVENT_ID_PREFIX: Final = "evt_"
# 8 random bytes give 16 hex characters, inside the 8-32 the protocol pattern allows.
ID_BYTES: Final = 8


def new_request_id() -> str:
    # token_hex gives a short id made of safe characters, matching the protocol pattern.
    return REQUEST_ID_PREFIX + secrets.token_hex(ID_BYTES)


def new_event_id() -> str:
    # Only the dev routes make one, as the mod normally does. Same shape as the mod's.
    return EVENT_ID_PREFIX + secrets.token_hex(ID_BYTES)
