"""The two guards the background handlers share: one attempt per key at a time, and an hourly cap.

Pure Python: time comes in as a clock, so tests move it by hand.
"""

from collections import deque
from collections.abc import Callable, Iterator
from contextlib import contextmanager
from typing import Final

HOUR_SECONDS: Final = 3600.0


class HourlyCap:
    """Allows at most `limit` attempts in any rolling hour, empty and failed ones included."""

    def __init__(self, limit: int, clock: Callable[[], float]) -> None:
        self._limit = limit
        self._clock = clock
        # Start times of the attempts in the last hour, oldest first.
        self._attempts: deque[float] = deque()

    def try_acquire(self) -> bool:
        """Count one attempt now and return True, or return False when the hour is full."""

        now = self._clock()

        # The deque is in time order, so the attempts over an hour old are always at the front.
        while self._attempts and now - self._attempts[0] >= HOUR_SECONDS:
            self._attempts.popleft()

        # Counted before the work starts, so the budget holds even when the work fails.
        if len(self._attempts) >= self._limit:
            return False
        self._attempts.append(now)
        return True


class InFlightGuard[Key]:
    """Remembers which keys are being worked on, so a second event for one can be skipped."""

    def __init__(self) -> None:
        self._keys: set[Key] = set()

    def __contains__(self, key: Key) -> bool:
        return key in self._keys

    @contextmanager
    def hold(self, key: Key) -> Iterator[None]:
        """Mark the key as in flight for the block, and free it however the block ends."""

        self._keys.add(key)
        try:
            yield
        finally:
            self._keys.discard(key)
