import asyncio
import logging
from datetime import UTC, datetime
from typing import Any

from fakes import FakeBridge

from machiavillager.application.handle_meeting_reply import HandleMeetingReply
from machiavillager.application.ports import (
    BridgeUnavailable,
    MeetingReplyRequest,
    MeetingReplyResult,
)
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    MeetingReplyData,
    MeetingReplyEvent,
)

REQUEST_ID = "act_0123456789abcdef"
PERSONA = "## Shared\nYou are a townsman.\n"
GOOD_LINE = "Good. Then keep up, and do not be late."


class FakeReplyWriter:
    """Stands in for the main-chain reply writer: answers with the given result, or raises."""

    def __init__(
        self,
        result: MeetingReplyResult | None = None,
        error: Exception | None = None,
        gate: asyncio.Event | None = None,
    ) -> None:
        self._result = result
        self._error = error
        self._gate = gate
        self.requests: list[MeetingReplyRequest] = []

    async def write_reply(self, request: MeetingReplyRequest) -> MeetingReplyResult | None:
        self.requests.append(request)
        if self._gate is not None:
            await self._gate.wait()
        if self._error is not None:
            raise self._error
        return self._result


def _event(
    meeting_id: str = "meet_01HZX8K2M9", scheme: str | None = None, *, open: bool = False
) -> MeetingReplyEvent:
    # The scheme is optional on the contract: it is added only when the test gives one.
    optional: dict[str, str] = {} if scheme is None else {"scheme": scheme}
    return MeetingReplyEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_01HZX8K2N7",
        event="meeting_reply",
        occurred_at=datetime(2026, 10, 18, 12, 10, 40, tzinfo=UTC),
        data=MeetingReplyData(
            meeting_id=meeting_id,
            player_name="Luciano",
            phase="regime",
            mood="calm",
            affinity=71,
            independence=30,
            stance="ally",
            text="Yes, I am in.",
            talk=["Luciano, sit down, we need to talk.", "Will you join me in the plan?"],
            open=open,
            **optional,
        ),
    )


def _handler(
    writer: FakeReplyWriter,
    bridge: FakeBridge,
    *,
    clock: Any = None,
    replies_per_hour: int = 24,
) -> HandleMeetingReply:
    return HandleMeetingReply(
        writer,
        bridge,
        lambda: REQUEST_ID,
        lambda: PERSONA,
        clock or (lambda: 1000.0),
        language=lambda: "en",
        profanity=lambda: "mild",
        replies_per_hour=replies_per_hour,
    )


def _run(handler: HandleMeetingReply, event: MeetingReplyEvent) -> None:
    asyncio.run(handler(event))


def _result(answer: str = "agree", line: str = GOOD_LINE, end: bool = False) -> MeetingReplyResult:
    return MeetingReplyResult(answer=answer, line=line, end=end)


def test_happy_path_sends_the_answer_and_the_line_for_the_same_meeting():
    bridge = FakeBridge()

    _run(_handler(FakeReplyWriter(_result()), bridge), _event())

    assert len(bridge.actions) == 1
    action = bridge.actions[0]
    assert action.action == "deliver_meeting_reply"
    assert action.args.meeting_id == "meet_01HZX8K2M9"
    assert action.args.answer == "agree"
    assert action.args.line == GOOD_LINE
    assert action.timeout_ms == 120_000


def test_the_scheme_reaches_the_reply_prompt_as_the_plan():
    # Affinity 71 is a liked band, so the plan may be said in the reaction.
    writer = FakeReplyWriter(_result())

    _run(_handler(writer, FakeBridge()), _event(scheme="legion"))

    facts = writer.requests[0].messages[3].content
    assert "His plan: the Emerald Empire, built as an empire held by an army" in facts


def test_the_writer_gets_the_player_answer_as_the_last_user_message():
    writer = FakeReplyWriter(_result())

    _run(_handler(writer, FakeBridge()), _event())

    messages = writer.requests[0].messages
    assert messages[-1].role == "user"
    assert "Yes, I am in." in messages[-1].content


def test_each_answer_value_is_sent_as_it_is():
    for answer in ("agree", "refuse", "unsure"):
        bridge = FakeBridge()

        _run(_handler(FakeReplyWriter(_result(answer=answer)), bridge), _event())

        assert bridge.actions[0].args.answer == answer


def test_an_unknown_answer_sends_nothing(caplog):
    bridge = FakeBridge()

    with caplog.at_level(logging.INFO):
        _run(_handler(FakeReplyWriter(_result(answer="maybe")), bridge), _event())

    assert bridge.actions == []
    assert "meeting reply refused: unknown answer" in caplog.text


def test_a_line_with_braces_sends_nothing():
    bridge = FakeBridge()

    _run(_handler(FakeReplyWriter(_result(line="Fine, {player}.")), bridge), _event())

    assert bridge.actions == []


def test_a_line_that_cleans_to_nothing_sends_nothing():
    bridge = FakeBridge()

    _run(_handler(FakeReplyWriter(_result(line="\U0001f600")), bridge), _event())

    assert bridge.actions == []


def test_a_line_over_200_characters_sends_nothing():
    bridge = FakeBridge()

    _run(_handler(FakeReplyWriter(_result(line="x" * 201)), bridge), _event())

    assert bridge.actions == []


def test_dashes_are_fixed_before_the_line_is_sent():
    bridge = FakeBridge()

    _run(_handler(FakeReplyWriter(_result(line="Fine — keep up.")), bridge), _event())

    assert "—" not in bridge.actions[0].args.line


def test_no_result_sends_nothing():
    bridge = FakeBridge()

    _run(_handler(FakeReplyWriter(None), bridge), _event())

    assert bridge.actions == []


def test_a_reply_in_flight_for_the_same_meeting_is_not_started_twice(caplog):
    gate = asyncio.Event()
    writer = FakeReplyWriter(_result(), gate=gate)
    bridge = FakeBridge()
    handler = _handler(writer, bridge)

    async def scenario() -> None:
        first = asyncio.create_task(handler(_event()))
        # One turn lets the first call reach the writer and wait on the gate.
        await asyncio.sleep(0)
        with caplog.at_level(logging.INFO):
            await handler(_event())
        gate.set()
        await first

    asyncio.run(scenario())

    assert len(writer.requests) == 1
    assert len(bridge.actions) == 1
    assert "meeting_reply skipped: in_flight" in caplog.text


def test_hourly_cap_skips_the_extra_reply(caplog):
    writer = FakeReplyWriter(_result())
    handler = _handler(writer, FakeBridge(), replies_per_hour=1)

    with caplog.at_level(logging.INFO):
        _run(handler, _event("meet_01HZX8K2M9"))
        _run(handler, _event("meet_01HZX8K2MA"))

    assert len(writer.requests) == 1
    assert "meeting_reply skipped: hourly_cap" in caplog.text


def test_hourly_cap_frees_up_after_an_hour():
    now = [1000.0]
    writer = FakeReplyWriter(_result())
    handler = _handler(writer, FakeBridge(), clock=lambda: now[0], replies_per_hour=1)

    _run(handler, _event("meet_01HZX8K2M9"))
    now[0] += 3600.0
    _run(handler, _event("meet_01HZX8K2MA"))

    assert len(writer.requests) == 2


def test_writer_failure_sends_nothing_and_does_not_raise(caplog):
    writer = FakeReplyWriter(error=RuntimeError("provider exploded"))
    bridge = FakeBridge()

    with caplog.at_level(logging.WARNING):
        _run(_handler(writer, bridge), _event())

    assert bridge.actions == []
    assert "meeting meet_01HZX8K2M9 reply writer failed: RuntimeError" in caplog.text
    assert "provider exploded" not in caplog.text


def test_no_mod_connected_sends_nothing_and_does_not_raise(caplog):
    bridge = FakeBridge(error=BridgeUnavailable())

    with caplog.at_level(logging.INFO):
        _run(_handler(FakeReplyWriter(_result()), bridge), _event())

    assert len(bridge.actions) == 1
    assert "meeting reply" in caplog.text
    assert "not sent: no mod is connected" in caplog.text


def test_mod_refusing_the_line_is_logged_not_raised(caplog):
    bridge = FakeBridge(status="failed")

    with caplog.at_level(logging.INFO):
        _run(_handler(FakeReplyWriter(_result()), bridge), _event())

    assert "deliver_meeting_reply not stored: failed" in caplog.text


def test_the_line_text_is_not_logged(caplog):
    with caplog.at_level(logging.INFO):
        _run(_handler(FakeReplyWriter(_result()), FakeBridge()), _event())

    assert "Good. Then keep up" not in caplog.text
    assert "finished: succeeded" in caplog.text


def test_he_ends_an_open_talk_when_the_writer_says_so():
    bridge = FakeBridge()

    _run(_handler(FakeReplyWriter(_result(end=True)), bridge), _event(open=True))

    assert bridge.actions[0].args.end is True


def test_the_floor_stays_open_when_the_writer_does_not_end_it():
    bridge = FakeBridge()

    _run(_handler(FakeReplyWriter(_result()), bridge), _event(open=True))

    assert bridge.actions[0].args.end is False


def test_the_end_flag_means_nothing_for_the_closing_question():
    bridge = FakeBridge()

    _run(_handler(FakeReplyWriter(_result(end=True)), bridge), _event())

    assert bridge.actions[0].args.end is False
