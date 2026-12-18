"""Answers one lines_needed event: writes a batch for its key and sends it as deliver_lines."""

import logging
import re
import time
from collections.abc import Callable
from contextlib import ExitStack
from dataclasses import dataclass
from typing import Final, NamedTuple

from pydantic import ValidationError

from machiavillager.application.attempt_guard import HourlyCap, InFlightGuard
from machiavillager.application.delivery import send_logged
from machiavillager.application.ports import BatchWriter, GameBridge
from machiavillager.domain.line_kinds import KIND_SPECS, PLAYER_SITUATIONS
from machiavillager.domain.npc_state import BAND_NAMES
from machiavillager.domain.protocol import (
    MAX_BATCH_LINES,
    MAX_TIMEOUT_MS,
    PROTOCOL_VERSION,
    DeliverLinesAction,
    DeliverLinesArgs,
    LineKind,
    LinesNeededEvent,
)
from machiavillager.domain.protocol.common import (
    NpcBand,
    NpcMood,
    NpcPhase,
    NpcSituation,
    without_none,
)

logger = logging.getLogger(__name__)

# A batch with fewer valid lines is not sent: a thin pool is not worth a delivery.
MIN_VALID_LINES: Final = 5


# The pool a batch is filed under: one kind, one phase, one mood, the band if the kind has one and
# the situation if he mutters about one. A different situation is a different pool.
class LineKey(NamedTuple):
    """The key of one pool of lines."""

    kind: LineKind
    phase: NpcPhase
    mood: NpcMood
    band: NpcBand | None
    situation: NpcSituation | None = None


# Punctuation that may follow {player} directly when it is a call: "{player}, ..." or "...!".
ADDRESS_PUNCTUATION: Final = ",!?.:"
_PLAYER_PLACEHOLDER: Final = re.compile(r"\{player\}")
_TRAILING_PUNCTUATION: Final = re.compile(r"[\s,!?.:]*")


def _player_is_address(line: str) -> bool:
    """Whether every {player} in the line is a call or an address, never a subject."""

    for match in _PLAYER_PLACEHOLDER.finditer(line):
        before = line[: match.start()]
        after = line[match.end() :]

        # Called by name: punctuation right after it, or the line ends there.
        if not after or after[0] in ADDRESS_PUNCTUATION:
            continue

        # Named last, after ", ": only punctuation and spaces may follow it.
        if before.endswith(", ") and _TRAILING_PUNCTUATION.fullmatch(after):
            continue
        return False
    return True


# A line shorter than this is a filler word or a cut-off piece, never a spoken line.
MIN_LINE_CHARS: Final = 12
# A stray quote means the list was split at it, so no line may carry one.
QUOTE_MARKS: Final = ('"', "“", "”")
# The placeholders that make a bark or hint a thought about a player or a village.
PLACEHOLDERS: Final = ("{player}", "{x}", "{z}")


def _is_whole_sentence(line: str) -> bool:
    """Whether a line has no stray quote, is long enough, and has more than one word."""

    stripped = line.strip()
    if any(mark in stripped for mark in QUOTE_MARKS):
        return False

    # A single word or a short piece is a cut-off fragment, not something he would say.
    return len(stripped) >= MIN_LINE_CHARS and " " in stripped


def _is_fragment(line: str) -> bool:
    """Whether a line starts mid-sentence: lowercase, and naming no player and no village."""

    stripped = line.strip()
    return stripped[:1].islower() and not any(p in stripped for p in PLACEHOLDERS)


def fits_kind(kind: LineKind, line: str, situation: NpcSituation | None = None) -> bool:
    """Whether a line uses only the placeholders its kind allows, with {player} as an address."""

    spec = KIND_SPECS[kind]
    # A debtor or a request line names the player it speaks to, so a mutter about one must carry
    # {player}.
    named = situation in PLAYER_SITUATIONS

    # A broken split leaves quotes, fragments and single words behind; no kind may keep them.
    if not _is_whole_sentence(line):
        return False

    # Mutter is said to himself, so it may start lowercase; every other kind is spoken to someone.
    if not spec.to_himself and _is_fragment(line):
        return False

    if spec.braceless and not named:
        return "{" not in line and "}" not in line
    if named and "{player}" not in line:
        return False

    # A kind with a village carries both numbers, since without them the line tells the player
    # nothing useful; the others have no place for the coordinates.
    has_x, has_z = "{x}" in line, "{z}" in line
    if spec.coordinates and not (has_x and has_z):
        return False
    if not spec.coordinates and (has_x or has_z):
        return False

    # Hurt names him at most once; the meeting opening names him, as a greeting does.
    count = line.count("{player}")
    if (spec.player == "once" and count > 1) or (spec.player == "required" and count == 0):
        return False
    return _player_is_address(line)


def _batch_args(key: LineKey, lines: list[str]) -> DeliverLinesArgs:
    """The deliver_lines args for one key and its lines. A kind with no band leaves the band out."""

    # The contract refuses an explicit null, so the band is set only when the kind has one.
    return DeliverLinesArgs(
        **without_none(
            kind=key.kind,
            phase=key.phase,
            mood=key.mood,
            lines=lines,
            band=key.band,
            situation=key.situation,
        )
    )


@dataclass(frozen=True)
class _Attempt:
    """When a key was last attempted, and whether that attempt sent any lines."""

    at: float
    produced: bool


class HandleLinesNeeded:
    """Fills the mod's line pools, with a wait per key and a cap on batches per hour."""

    def __init__(
        self,
        writer: BatchWriter,
        bridge: GameBridge,
        new_request_id: Callable[[], str],
        clock: Callable[[], float] = time.monotonic,
        *,
        batches_per_hour: int,
        refresh_seconds: int,
        retry_seconds: int,
    ) -> None:
        self._writer = writer
        self._bridge = bridge
        self._new_request_id = new_request_id
        self._clock = clock
        self._cap = HourlyCap(batches_per_hour, clock)
        self._refresh_seconds = refresh_seconds
        self._retry_seconds = retry_seconds
        self._in_flight = InFlightGuard[LineKey]()
        self._last_attempt: dict[LineKey, _Attempt] = {}

    async def __call__(self, event: LinesNeededEvent) -> None:
        data = event.data
        key = LineKey(data.kind, data.phase, data.mood, data.band, data.situation)
        now = self._clock()

        reason = self._skip_reason(key, now)

        # The cap counts every attempt in the last hour, empty ones too, so the budget holds. It is
        # asked last because asking is what counts the attempt.
        if reason is None and not self._cap.try_acquire():
            reason = "hourly_cap"
        if reason is not None:
            logger.info("lines_needed skipped: %s", reason)
            return

        # A banded key writes the five bands in one call, so it takes its own path.
        if key.band is not None:
            await self._deliver_banded(key, now)
            return

        # Held while the writer runs, so a second event for this key is skipped while it works.
        produced = False
        try:
            with self._in_flight.hold(key):
                produced = await self._deliver(key)
        finally:
            self._last_attempt[key] = _Attempt(at=now, produced=produced)

    def _skip_reason(self, key: LineKey, now: float) -> str | None:
        """Why this event gets no batch before the hourly cap is asked, or None."""

        # Two batches for one key at once would fill its pool twice.
        if key in self._in_flight:
            return "in_flight"

        # A key that got lines waits the refresh time; an empty one waits the shorter retry.
        last = self._last_attempt.get(key)
        if last is not None:
            wait = self._refresh_seconds if last.produced else self._retry_seconds
            if now - last.at < wait:
                return "key_cooldown"
        return None

    async def _deliver(self, key: LineKey) -> bool:
        """Write one batch and send it. True when the mod was sent lines."""

        raw = await self._writer.write_batch(key.kind, key.phase, key.mood, key.band, key.situation)
        return await self._send_checked(key, raw)

    async def _send_checked(self, key: LineKey, raw: list[str]) -> bool:
        """Check the raw lines of one key and send them. True when the mod stored them."""

        lines = self._checked_lines(key, raw)

        # A thin batch counts as an empty attempt, so the short retry wait applies.
        if len(lines) < MIN_VALID_LINES:
            logger.info("lines_needed dropped: only %d valid lines", len(lines))
            return False

        # Timeout matches the speak action: the mod may take as long as it needs to store the batch.
        action = DeliverLinesAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=self._new_request_id(),
            action="deliver_lines",
            args=_batch_args(key, lines),
            timeout_ms=MAX_TIMEOUT_MS,
        )
        # Only a stored batch counts as sent; any other end leaves the key on the short retry wait.
        status = await send_logged(self._bridge, action, "lines")
        if status is None:
            return False

        # Only the request id and the status are logged, never the lines.
        logger.info("lines %s finished: %s", action.request_id, status.status)
        return True

    async def _deliver_banded(self, key: LineKey, now: float) -> None:
        """Write the five bands in one call, then send each band that has enough lines."""

        keys = {band: key._replace(band=band) for band in BAND_NAMES}
        produced: dict[NpcBand, bool] = dict.fromkeys(BAND_NAMES, False)
        try:
            # Every band is held, so an event for any band of this kind, phase and mood is skipped.
            with ExitStack() as holds:
                for band in BAND_NAMES:
                    holds.enter_context(self._in_flight.hold(keys[band]))
                raw = await self._writer.write_band_batch(key.kind, key.phase, key.mood)

                # One band's thin or failed batch does not stop the other bands.
                for band in BAND_NAMES:
                    produced[band] = await self._send_checked(keys[band], raw.get(band, []))
        finally:
            # The attempt is recorded for all five keys, so each band keeps its own wait.
            for band in BAND_NAMES:
                self._last_attempt[keys[band]] = _Attempt(at=now, produced=produced[band])

    def _checked_lines(self, key: LineKey, raw: list[str]) -> list[str]:
        """Keep the lines the contract and their kind accept, at most the batch limit."""

        # Each line is checked alone, so one bad line is dropped and the rest of the batch is kept.
        kept: list[str] = []
        contract_failed = 0
        kind_failed = 0
        for line in raw:
            try:
                _batch_args(key, [line])
            except ValidationError:
                contract_failed += 1
                continue

            # The contract only knows the braces; the kind decides which of them a line may use.
            if not fits_kind(key.kind, line, key.situation):
                kind_failed += 1
                continue
            kept.append(line)

        # Each dropped line is counted once, under the first rule it failed.
        dropped = contract_failed + kind_failed
        if dropped:
            logger.info(
                "lines_needed: dropped %d (contract %d, kind rule %d)",
                dropped,
                contract_failed,
                kind_failed,
            )
        return kept[:MAX_BATCH_LINES]
