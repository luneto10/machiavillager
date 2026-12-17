import asyncio
import logging
from datetime import UTC, datetime

import pytest
from fakes import FakeBridge, FakeClock

from machiavillager.application.handle_lines_needed import (
    MIN_VALID_LINES,
    HandleLinesNeeded,
    fits_kind,
)
from machiavillager.application.ports import BridgeUnavailable
from machiavillager.domain.npc_state import BAND_NAMES
from machiavillager.domain.protocol import (
    MAX_TIMEOUT_MS,
    PROTOCOL_VERSION,
    LinesNeededData,
    LinesNeededEvent,
)

REQUEST_ID = "act_0123456789abcdef"
START = 1000.0
ONE_HOUR = 3600.0

# Distinct valid hint lines, exactly the minimum batch size.
HINT_LINES = [f"{{player}}, village {i} is at {{x}}, {{z}}." for i in range(MIN_VALID_LINES)]
# Plain lines, valid for bark and mutter.
PLAIN_LINES = [f"Plain line number {i} here." for i in range(MIN_VALID_LINES)]


class FakeBatchWriter:
    """Stands in for the batch writer: each call takes the next answer, then answers []."""

    def __init__(
        self,
        answers: list[list[str]] | None = None,
        gate: asyncio.Event | None = None,
        band_answers: list[dict[str, list[str]]] | None = None,
    ) -> None:
        self._answers = list(answers or [])
        self._band_answers = list(band_answers or [])
        self._gate = gate
        self.calls: list[tuple[str, str, str, str | None, str | None]] = []
        self.band_calls: list[tuple[str, str, str]] = []

    async def write_batch(
        self,
        kind: str,
        phase: str,
        mood: str,
        band: str | None = None,
        situation: str | None = None,
    ) -> list[str]:
        self.calls.append((kind, phase, mood, band, situation))
        if self._gate is not None:
            await self._gate.wait()
        if not self._answers:
            return []
        return list(self._answers.pop(0))

    async def write_band_batch(self, kind: str, phase: str, mood: str) -> dict[str, list[str]]:
        self.band_calls.append((kind, phase, mood))
        if self._gate is not None:
            await self._gate.wait()
        if not self._band_answers:
            return {}
        return self._band_answers.pop(0)


def _handler(
    writer: FakeBatchWriter,
    bridge: FakeBridge,
    clock: FakeClock,
    *,
    per_hour: int = 6,
) -> HandleLinesNeeded:
    return HandleLinesNeeded(
        writer,
        bridge,
        lambda: REQUEST_ID,
        clock,
        batches_per_hour=per_hour,
        refresh_seconds=1200,
        retry_seconds=120,
    )


def _event(
    kind: str = "hint",
    phase: str = "seeds",
    mood: str = "bored",
    event_id: str = "evt_test00000001",
    band: str | None = None,
    situation: str | None = None,
) -> LinesNeededEvent:
    fields = {"kind": kind, "phase": phase, "mood": mood}
    # Only a banded kind sends its band; an absent band is left out, never sent as null.
    if band is not None:
        fields["band"] = band
    # Only mutter sends a situation; an absent one is left out the same way.
    if situation is not None:
        fields["situation"] = situation
    return LinesNeededEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id=event_id,
        event="lines_needed",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=LinesNeededData(**fields),
    )


def _run(handler: HandleLinesNeeded, event: LinesNeededEvent) -> None:
    asyncio.run(handler(event))


@pytest.mark.parametrize(
    ("kind", "line"),
    [
        ("hint", "{player}, olha a vila em {x}, {z}."),
        ("hint", "Olha a vila em {x}, {z}, {player}!"),
        ("hint", "Ei, {player}! A vila fica em {x}, {z}."),
        ("bark", "Ei, {player}!"),
        ("bark", "Hey {player}, careful."),
    ],
)
def test_player_used_as_an_address_fits_bark_and_hint(kind, line):
    assert fits_kind(kind, line)


@pytest.mark.parametrize(
    ("kind", "line"),
    [
        ("hint", "{player} viu a vila em {x} {z}"),
        ("bark", "{player} foi pra mina"),
    ],
)
def test_player_as_the_subject_of_a_sentence_fails_bark_and_hint(kind, line):
    assert not fits_kind(kind, line)


@pytest.mark.parametrize(
    "line",
    [
        '"E aí {player}',
        'o dia tá gostoso hoje."',
        '"O que cê vai fazer mais tarde {player}"',
        '"Viu aquele meme novo?"',
    ],
)
def test_broken_split_fragments_are_rejected_for_bark(line):
    assert not fits_kind("bark", line)


@pytest.mark.parametrize(
    "line",
    [
        "Ei {player}, cuidado com a lava.",
        "Gravel sempre cai em quem cava.",
        "Oi tudo bem!",
    ],
)
def test_whole_sentences_are_kept_for_bark(line):
    assert fits_kind("bark", line)


@pytest.mark.parametrize(
    ("kind", "line"),
    [
        ("bark", "Oi tudo bem"),
        ("bark", "Cuidadosamente"),
        ("hint", "“{player}”, a vila fica em {x}, {z}."),
        ("mutter", "Oi tudo bem"),
    ],
)
def test_short_single_word_or_curly_quoted_lines_fail_every_kind(kind, line):
    assert not fits_kind(kind, line)


@pytest.mark.parametrize(
    ("kind", "line"),
    [
        ("bark", "o dia tá gostoso hoje."),
        ("hint", "o dia tá gostoso hoje."),
    ],
)
def test_lowercase_fragment_without_a_placeholder_fails_bark_and_hint(kind, line):
    assert not fits_kind(kind, line)


def test_mutter_may_start_lowercase():
    assert fits_kind("mutter", "gravel sempre cai em quem cava.")


@pytest.mark.parametrize(
    ("kind", "line"),
    [
        ("hint", "A vila fica em {x}, {z}."),
        ("bark", "Hey you there."),
    ],
)
def test_lines_without_player_are_not_checked_for_address(kind, line):
    assert fits_kind(kind, line)


@pytest.mark.parametrize(
    ("kind", "line", "kept"),
    [
        # Bark takes {player} only; a coordinate in a bark is dropped.
        ("bark", "{player}, morning.", True),
        ("bark", "{player}, go to {x}.", False),
        # Mutter has no braces; a named player in a mutter is dropped.
        ("mutter", "Hmm, the rain again.", True),
        ("mutter", "Hmm, {player} again.", False),
        # Hint needs both coordinates; a hint without them is useless.
        ("hint", "{player}, the village is at {x}, {z}.", True),
        ("hint", "{player}, nice day.", False),
    ],
)
def test_each_kind_keeps_only_the_placeholders_it_allows(kind, line, kept):
    writer = FakeBatchWriter([[line] * MIN_VALID_LINES])
    bridge = FakeBridge()

    _run(_handler(writer, bridge, FakeClock()), _event(kind=kind))

    expected = [[line] * MIN_VALID_LINES] if kept else []
    assert [action.args.lines for action in bridge.actions] == expected


def test_four_valid_lines_are_not_delivered_and_wait_the_retry_time(caplog):
    writer = FakeBatchWriter([HINT_LINES[:4], HINT_LINES])
    bridge = FakeBridge()
    clock = FakeClock()
    handler = _handler(writer, bridge, clock)

    with caplog.at_level(logging.INFO):
        _run(handler, _event())
    assert bridge.actions == []
    assert "lines_needed dropped: only 4 valid lines" in caplog.text

    # Counted as empty, so the 120 s retry applies, not the 1200 s refresh.
    clock.now += 100
    _run(handler, _event(event_id="evt_test00000002"))
    assert len(writer.calls) == 1

    clock.now += 21
    _run(handler, _event(event_id="evt_test00000003"))
    assert len(writer.calls) == 2
    assert len(bridge.actions) == 1


def test_five_valid_lines_are_delivered():
    bridge = FakeBridge()

    _run(_handler(FakeBatchWriter([HINT_LINES]), bridge, FakeClock()), _event())

    assert [action.args.lines for action in bridge.actions] == [HINT_LINES]


@pytest.mark.parametrize("reported", ["rejected", "failed"])
def test_a_status_that_is_not_success_retries_after_the_retry_time(reported, caplog):
    writer = FakeBatchWriter([HINT_LINES, HINT_LINES])
    clock = FakeClock()
    handler = _handler(writer, FakeBridge(status=reported), clock)

    with caplog.at_level(logging.INFO):
        _run(handler, _event())
    assert f"deliver_lines not stored: {reported}" in caplog.text

    # Not stored counts as an empty attempt, so the 120 s retry applies, not the 1200 s refresh.
    clock.now += 100
    _run(handler, _event(event_id="evt_test00000002"))
    assert len(writer.calls) == 1

    clock.now += 21
    _run(handler, _event(event_id="evt_test00000003"))
    assert len(writer.calls) == 2


def test_a_succeeded_status_waits_the_long_refresh_time():
    writer = FakeBatchWriter([HINT_LINES, HINT_LINES])
    clock = FakeClock()
    handler = _handler(writer, FakeBridge(), clock)
    _run(handler, _event())

    # Past the retry time but inside the 1200 s refresh, so the key is still skipped.
    clock.now += 121
    _run(handler, _event(event_id="evt_test00000002"))
    assert len(writer.calls) == 1

    clock.now += 1100
    _run(handler, _event(event_id="evt_test00000003"))
    assert len(writer.calls) == 2


def test_the_drop_log_names_the_rule_each_line_failed(caplog):
    writer = FakeBatchWriter(
        [
            [
                "Hi {name}.",
                "{player}, go to {x}.",
                "Fine weather for digging today.",
                "Ok, let us keep going.",
                "Yes, that is a good plan.",
                "Sure thing, my friend.",
            ]
        ]
    )

    with caplog.at_level(logging.INFO):
        _run(_handler(writer, FakeBridge(), FakeClock()), _event(kind="bark"))

    assert "dropped 2 (contract 1, kind rule 1)" in caplog.text


def test_sends_one_action_with_the_key_and_the_lines():
    writer = FakeBatchWriter([HINT_LINES])
    bridge = FakeBridge()

    _run(_handler(writer, bridge, FakeClock()), _event())

    assert writer.calls == [("hint", "seeds", "bored", None, None)]
    assert len(bridge.actions) == 1
    action = bridge.actions[0]
    assert action.action == "deliver_lines"
    assert action.request_id == REQUEST_ID
    assert action.timeout_ms == MAX_TIMEOUT_MS
    assert action.args.kind == "hint"
    assert action.args.phase == "seeds"
    assert action.args.mood == "bored"
    assert action.args.lines == HINT_LINES


def test_a_line_with_a_bad_brace_is_dropped_and_the_rest_kept(caplog):
    writer = FakeBatchWriter(
        [
            [
                "Hi {name}.",
                "Good morning, my friends.",
                "Fine weather for digging today.",
                "Ok, let us keep going.",
                "Yes, that is a good plan.",
                "Sure thing, my friend.",
            ]
        ]
    )
    bridge = FakeBridge()

    # Bark takes no coordinates, so the plain line is kept and the bad brace is dropped.
    with caplog.at_level(logging.INFO):
        _run(_handler(writer, bridge, FakeClock()), _event(kind="bark"))

    assert bridge.actions[0].args.lines == [
        "Good morning, my friends.",
        "Fine weather for digging today.",
        "Ok, let us keep going.",
        "Yes, that is a good plan.",
        "Sure thing, my friend.",
    ]
    assert "dropped 1 (contract 1, kind rule 0)" in caplog.text


def test_no_action_when_the_writer_returns_nothing():
    bridge = FakeBridge()

    _run(_handler(FakeBatchWriter([[]]), bridge, FakeClock()), _event())

    assert bridge.actions == []


def test_no_action_when_every_line_fails_the_contract():
    bridge = FakeBridge()

    _run(_handler(FakeBatchWriter([["Hi {name}."]]), bridge, FakeClock()), _event())

    assert bridge.actions == []


def test_same_key_within_the_refresh_time_is_skipped(caplog):
    writer = FakeBatchWriter([HINT_LINES, HINT_LINES])
    clock = FakeClock()
    handler = _handler(writer, FakeBridge(), clock)
    _run(handler, _event())

    clock.now += 100
    with caplog.at_level(logging.INFO):
        _run(handler, _event(event_id="evt_test00000002"))

    assert len(writer.calls) == 1
    assert "lines_needed skipped: key_cooldown" in caplog.text

    # Once the refresh time has passed, the same key may be written again.
    clock.now += 1100
    _run(handler, _event(event_id="evt_test00000003"))
    assert len(writer.calls) == 2


def test_failed_attempt_retries_after_the_retry_time_not_before():
    writer = FakeBatchWriter([[], HINT_LINES])
    bridge = FakeBridge()
    clock = FakeClock()
    handler = _handler(writer, bridge, clock)
    _run(handler, _event())

    # The empty attempt waits the retry time (120 s), not the refresh time (1200 s).
    clock.now += 100
    _run(handler, _event(event_id="evt_test00000002"))
    assert len(writer.calls) == 1

    clock.now += 21
    _run(handler, _event(event_id="evt_test00000003"))
    assert len(writer.calls) == 2
    assert len(bridge.actions) == 1


def test_hourly_cap_blocks_the_seventh_batch_and_releases_after_an_hour(caplog):
    keys = [
        ("bark", "partner", "calm"),
        ("bark", "partner", "bored"),
        ("bark", "partner", "irritated"),
        ("bark", "seeds", "calm"),
        ("bark", "seeds", "bored"),
        ("bark", "seeds", "irritated"),
        ("hint", "seeds", "calm"),
    ]
    writer = FakeBatchWriter([PLAIN_LINES] * len(keys))
    clock = FakeClock()
    handler = _handler(writer, FakeBridge(), clock, per_hour=6)

    # Six batches in six seconds fill the hour's budget.
    for offset, (kind, phase, mood) in enumerate(keys[:6]):
        clock.now = START + offset
        _run(handler, _event(kind, phase, mood, event_id=f"evt_test0000000{offset}"))
    assert len(writer.calls) == 6

    # The seventh key is refused while the first attempt is still inside the hour.
    clock.now = START + 10
    with caplog.at_level(logging.INFO):
        _run(handler, _event(*keys[6], event_id="evt_test00000070"))
    assert len(writer.calls) == 6
    assert "lines_needed skipped: hourly_cap" in caplog.text

    # An hour after the first attempt, that attempt no longer counts and the seventh key goes.
    clock.now = START + ONE_HOUR
    _run(handler, _event(*keys[6], event_id="evt_test00000071"))
    assert len(writer.calls) == 7


def test_same_key_already_being_written_is_skipped(caplog):
    async def scenario() -> FakeBatchWriter:
        gate = asyncio.Event()
        writer = FakeBatchWriter([HINT_LINES], gate=gate)
        handler = _handler(writer, FakeBridge(), FakeClock())

        first = asyncio.create_task(handler(_event()))
        # Let the first call reach the writer and wait there, so its key is in flight.
        await asyncio.sleep(0)
        await handler(_event(event_id="evt_test00000002"))

        gate.set()
        await first
        return writer

    with caplog.at_level(logging.INFO):
        writer = asyncio.run(scenario())

    assert len(writer.calls) == 1
    assert "lines_needed skipped: in_flight" in caplog.text


@pytest.mark.parametrize(
    ("kind", "line"),
    [
        ("hurt", "{player}, that hurt!"),
        ("hurt", "Ow! Watch it, {player}."),
        ("hurt", "Ow, that hurt a lot."),
        ("meeting_opening", "{player}, sit down, we need to talk."),
        ("meeting_village", "I found a village at {x}, {z}, worth a look."),
        ("teleport", "Finally, I caught up."),
        ("meeting_status", "I have been counting seeds all week."),
        ("meeting_bond", "Hm. I have my opinion of you."),
        ("meeting_independence", "I dig my own holes now, thanks."),
        ("meeting_closing", "That is all, you may go."),
        ("meeting_rude", "How rude, walking out on me."),
    ],
)
def test_new_kinds_accept_the_placeholders_they_allow(kind, line):
    assert fits_kind(kind, line)


@pytest.mark.parametrize(
    ("kind", "line"),
    [
        # Hurt names him at most once, and never with coordinates.
        ("hurt", "{player} and {player} again!"),
        ("hurt", "Ow, {player} at {x}, {z}!"),
        # He is addressed, never spoken about as the subject.
        ("hurt", "{player} hit the wall hard."),
        ("meeting_opening", "Sit down, {player} is the subject."),
        # A meeting opening with no player to open to is not a greeting.
        ("meeting_opening", "Sit down, we need to talk."),
        # A village without its coordinates tells the player nothing.
        ("meeting_village", "I found a village, worth a look."),
        # The kinds that name nobody carry no braces at all.
        ("teleport", "Finally, {player}, I caught up."),
        ("meeting_status", "I have been counting seeds for {player}."),
        ("meeting_closing", "That is all, {x}."),
        ("meeting_rude", "How rude, {player}."),
    ],
)
def test_new_kinds_reject_the_placeholders_they_forbid(kind, line):
    assert not fits_kind(kind, line)


def test_band_reaches_the_writer_and_is_echoed_in_deliver_lines():
    writer = FakeBatchWriter(band_answers=[_band_lines()])
    bridge = FakeBridge()

    _run(
        _handler(writer, bridge, FakeClock()),
        _event(kind="hurt", mood="irritated", band="despised"),
    )

    assert writer.band_calls == [("hurt", "seeds", "irritated")]
    assert [action.args.band for action in bridge.actions] == list(BAND_NAMES)


def test_a_band_event_after_a_banded_call_waits_the_refresh_time_not_a_second_call():
    writer = FakeBatchWriter(band_answers=[_band_lines(), _band_lines()])
    handler = _handler(writer, FakeBridge(), FakeClock())

    _run(handler, _event(kind="hurt", band="despised"))
    _run(handler, _event(kind="hurt", band="adored", event_id="evt_test00000002"))

    assert len(writer.band_calls) == 1
    assert writer.calls == []


def _band_lines() -> dict[str, list[str]]:
    """One valid batch per band, each with its own lines so a mix-up shows."""

    return {
        band: [f"{band.capitalize()} line {i} here." for i in range(MIN_VALID_LINES)]
        for band in BAND_NAMES
    }


def test_one_band_call_delivers_one_action_per_band():
    writer = FakeBatchWriter(band_answers=[_band_lines()])
    bridge = FakeBridge()

    _run(_handler(writer, bridge, FakeClock()), _event(kind="hurt", band="neutral"))

    assert writer.band_calls == [("hurt", "seeds", "bored")]
    assert writer.calls == []
    assert [action.args.band for action in bridge.actions] == list(BAND_NAMES)
    assert bridge.actions[1].args.lines == _band_lines()["distrusted"]


def test_a_thin_band_is_not_delivered_while_the_others_are(caplog):
    answers = _band_lines()
    answers["distrusted"] = answers["distrusted"][:4]
    bridge = FakeBridge()

    with caplog.at_level(logging.INFO):
        _run(
            _handler(FakeBatchWriter(band_answers=[answers]), bridge, FakeClock()),
            _event(kind="hurt", band="neutral"),
        )

    assert "lines_needed dropped: only 4 valid lines" in caplog.text
    assert [action.args.band for action in bridge.actions] == [
        band for band in BAND_NAMES if band != "distrusted"
    ]


def test_a_banded_call_counts_once_against_the_hourly_cap(caplog):
    writer = FakeBatchWriter(band_answers=[_band_lines()])
    handler = _handler(writer, FakeBridge(), FakeClock(), per_hour=1)
    _run(handler, _event(kind="hurt", band="neutral"))

    # The five bands cost one attempt, so a different triple is refused by the hour's budget.
    with caplog.at_level(logging.INFO):
        _run(handler, _event(kind="hurt", mood="calm", band="neutral", event_id="evt_test00000002"))

    assert len(writer.band_calls) == 1
    assert "lines_needed skipped: hourly_cap" in caplog.text


def test_another_band_of_the_same_triple_is_skipped_while_the_call_runs(caplog):
    async def scenario() -> FakeBatchWriter:
        gate = asyncio.Event()
        writer = FakeBatchWriter(band_answers=[_band_lines()], gate=gate)
        handler = _handler(writer, FakeBridge(), FakeClock())

        first = asyncio.create_task(handler(_event(kind="hurt", band="despised")))
        # Let the first call reach the writer and wait there, so all five keys are in flight.
        await asyncio.sleep(0)
        await handler(_event(kind="hurt", band="adored", event_id="evt_test00000002"))

        gate.set()
        await first
        return writer

    with caplog.at_level(logging.INFO):
        writer = asyncio.run(scenario())

    assert len(writer.band_calls) == 1
    assert "lines_needed skipped: in_flight" in caplog.text


def test_after_a_banded_call_every_band_waits_the_refresh_time():
    writer = FakeBatchWriter(band_answers=[_band_lines(), _band_lines()])
    clock = FakeClock()
    handler = _handler(writer, FakeBridge(), clock)
    _run(handler, _event(kind="hurt", band="despised"))

    # The adored pool got lines in that call, so it waits the 1200 s refresh, not the 120 s retry.
    clock.now += 121
    _run(handler, _event(kind="hurt", band="adored", event_id="evt_test00000002"))
    assert len(writer.band_calls) == 1

    clock.now += 1100
    _run(handler, _event(kind="hurt", band="adored", event_id="evt_test00000003"))
    assert len(writer.band_calls) == 2


def test_a_mutter_event_still_makes_one_single_key_call():
    writer = FakeBatchWriter([PLAIN_LINES])
    bridge = FakeBridge()

    _run(_handler(writer, bridge, FakeClock()), _event(kind="mutter"))

    assert writer.calls == [("mutter", "seeds", "bored", None, None)]
    assert writer.band_calls == []
    assert len(bridge.actions) == 1
    assert bridge.actions[0].args.band is None


def test_a_mutter_in_a_situation_is_its_own_pool_and_delivers_with_it():
    writer = FakeBatchWriter([PLAIN_LINES, PLAIN_LINES])
    bridge = FakeBridge()
    handler = _handler(writer, bridge, FakeClock())

    _run(handler, _event(kind="mutter"))
    _run(handler, _event(kind="mutter", situation="rain"))

    # The plain pool and the rain pool are two separate calls, each with its own key.
    assert writer.calls == [
        ("mutter", "seeds", "bored", None, None),
        ("mutter", "seeds", "bored", None, "rain"),
    ]
    assert [action.args.situation for action in bridge.actions] == [None, "rain"]


def test_the_same_situation_waits_the_refresh_time_like_any_other_pool():
    writer = FakeBatchWriter([PLAIN_LINES, PLAIN_LINES])
    handler = _handler(writer, FakeBridge(), FakeClock())

    _run(handler, _event(kind="mutter", situation="night"))
    _run(handler, _event(kind="mutter", situation="night"))

    assert len(writer.calls) == 1


def test_no_mod_connected_is_logged_and_counts_as_an_empty_attempt(caplog):
    writer = FakeBatchWriter([HINT_LINES, HINT_LINES])
    clock = FakeClock()
    handler = _handler(writer, FakeBridge(error=BridgeUnavailable("no mod")), clock)

    with caplog.at_level(logging.INFO):
        _run(handler, _event())

    assert "not sent: no mod is connected" in caplog.text

    # Counted as empty, so the short retry wait applies, not the refresh wait.
    clock.now += 100
    _run(handler, _event(event_id="evt_test00000002"))
    assert len(writer.calls) == 1

    clock.now += 21
    _run(handler, _event(event_id="evt_test00000003"))
    assert len(writer.calls) == 2
