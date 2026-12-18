import asyncio
import logging
from datetime import UTC, datetime
from typing import Any

from fakes import FakeBridge

from machiavillager.application.handle_meeting_needed import HandleMeetingNeeded
from machiavillager.application.meeting_prompt import MEETING_USER_MESSAGE
from machiavillager.application.ports import BridgeUnavailable, MeetingDraft, MeetingRequest
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    MeetingNeededData,
    MeetingNeededEvent,
)

REQUEST_ID = "act_0123456789abcdef"
PERSONA = "## Shared\nYou are a townsman.\n"
# A talk for the village meeting below, one line per topic, with the village numbers in it.
VILLAGE_TOPICS = ["opening", "status", "village", "closing"]
VILLAGE_LINES = [
    "Luciano, sit down, we need to talk.",
    "I have been counting seeds all week.",
    "The village at 120, -340 is worth a look.",
    "That is all, you may go.",
]


class FakeMeetingWriter:
    """Stands in for the main-chain writer: answers with the given lines, or raises."""

    def __init__(
        self,
        answer: list[str] | None = None,
        error: Exception | None = None,
        gate: asyncio.Event | None = None,
        request_days: int | None = None,
    ) -> None:
        self._answer = answer or []
        self._request_days = request_days
        self._error = error
        self._gate = gate
        self.requests: list[MeetingRequest] = []

    async def write_meeting(self, request: MeetingRequest) -> MeetingDraft:
        self.requests.append(request)
        if self._gate is not None:
            await self._gate.wait()
        if self._error is not None:
            raise self._error
        return MeetingDraft(list(self._answer), self._request_days)


def _event(
    meeting_id: str = "meet_01HZX8K2M9",
    topics: list[str] | None = None,
    village: dict | None = None,
    scheme: str | None = None,
    gossip_about: str | None = None,
) -> MeetingNeededEvent:
    fields: dict[str, Any] = {
        "meeting_id": meeting_id,
        "player_name": "Luciano",
        "phase": "seeds",
        "mood": "calm",
        "affinity": 62,
        "independence": 40,
        "stance": "undecided",
        "topics": topics or VILLAGE_TOPICS,
    }
    if village is not None:
        fields["village"] = village
    if scheme is not None:
        fields["scheme"] = scheme
    if gossip_about is not None:
        fields["gossip_about"] = gossip_about
    return MeetingNeededEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_01HZX8K2M9",
        event="meeting_needed",
        occurred_at=datetime(2026, 10, 18, 12, 0, tzinfo=UTC),
        data=MeetingNeededData(**fields),
    )


def _village_event(meeting_id: str = "meet_01HZX8K2M9") -> MeetingNeededEvent:
    return _event(meeting_id=meeting_id, village={"x": 120, "z": -340})


def _handler(
    writer: FakeMeetingWriter,
    bridge: FakeBridge,
    *,
    clock: Any = None,
    meetings_per_hour: int = 12,
    language: Any = lambda: "en",
    book: Any = None,
) -> HandleMeetingNeeded:
    return HandleMeetingNeeded(
        writer,
        bridge,
        lambda: REQUEST_ID,
        lambda: PERSONA,
        clock or (lambda: 1000.0),
        language=language,
        profanity=lambda: "mild",
        meetings_per_hour=meetings_per_hour,
        book=book,
    )


def _run(handler: HandleMeetingNeeded, event: MeetingNeededEvent) -> None:
    asyncio.run(handler(event))


def test_happy_path_sends_the_whole_talk_with_the_same_meeting_id():
    writer = FakeMeetingWriter(VILLAGE_LINES)
    bridge = FakeBridge()

    _run(_handler(writer, bridge), _village_event())

    assert len(bridge.actions) == 1
    action = bridge.actions[0]
    assert action.action == "deliver_meeting"
    assert action.args.meeting_id == "meet_01HZX8K2M9"
    assert action.args.lines == VILLAGE_LINES


def test_the_writer_gets_the_prompt_with_the_request_last():
    writer = FakeMeetingWriter(VILLAGE_LINES)

    _run(_handler(writer, FakeBridge()), _village_event())

    messages = writer.requests[0].messages
    assert messages[-1].content == MEETING_USER_MESSAGE
    assert "Write exactly 4 lines" in messages[0].content


def test_line_text_is_not_logged(caplog):
    writer = FakeMeetingWriter(VILLAGE_LINES)

    with caplog.at_level(logging.INFO):
        _run(_handler(writer, FakeBridge()), _village_event())

    assert "Luciano, sit down" not in caplog.text
    assert "finished: succeeded" in caplog.text


def test_wrong_line_count_is_not_sent(caplog):
    writer = FakeMeetingWriter(VILLAGE_LINES[:3])
    bridge = FakeBridge()

    with caplog.at_level(logging.INFO):
        _run(_handler(writer, bridge), _village_event())

    assert bridge.actions == []
    assert "refused: 3 lines for 4 topics" in caplog.text


def test_village_line_without_the_numbers_is_not_sent():
    lines = [*VILLAGE_LINES[:2], "The village is worth a look.", VILLAGE_LINES[3]]
    bridge = FakeBridge()

    _run(_handler(FakeMeetingWriter(lines), bridge), _village_event())

    assert bridge.actions == []


def test_village_line_with_a_wrong_number_is_not_sent():
    # 120 is in the line, but -34 is not the village's z (-340), so the whole script is refused.
    lines = [*VILLAGE_LINES[:2], "The village at 120, -34 is worth a look.", VILLAGE_LINES[3]]
    bridge = FakeBridge()

    _run(_handler(FakeMeetingWriter(lines), bridge), _village_event())

    assert bridge.actions == []


def test_village_number_inside_a_longer_number_does_not_count():
    # 1200 contains 120 but is not 120, so the village line is refused.
    lines = [*VILLAGE_LINES[:2], "The village at 1200, -340 is worth a look.", VILLAGE_LINES[3]]
    bridge = FakeBridge()

    _run(_handler(FakeMeetingWriter(lines), bridge), _village_event())

    assert bridge.actions == []


def test_a_brace_anywhere_refuses_the_script():
    lines = [*VILLAGE_LINES[:3], "That is all, {player}."]
    bridge = FakeBridge()

    _run(_handler(FakeMeetingWriter(lines), bridge), _village_event())

    assert bridge.actions == []


def test_dashes_are_fixed_before_the_talk_is_sent():
    lines = [*VILLAGE_LINES[:3], "That is all — you may go."]
    bridge = FakeBridge()

    _run(_handler(FakeMeetingWriter(lines), bridge), _village_event())

    assert "—" not in bridge.actions[0].args.lines[3]
    assert bridge.actions[0].args.lines[3] == "That is all, you may go."


def test_a_line_that_cleans_to_nothing_refuses_the_script():
    lines = [*VILLAGE_LINES[:3], "\U0001f600"]
    bridge = FakeBridge()

    _run(_handler(FakeMeetingWriter(lines), bridge), _village_event())

    assert bridge.actions == []


def test_talk_without_a_village_is_sent_without_numbers():
    topics = ["opening", "status", "closing"]
    bridge = FakeBridge()

    _run(
        _handler(FakeMeetingWriter(["Sit down.", "I have been busy.", "That is all."]), bridge),
        _event(topics=topics),
    )

    assert len(bridge.actions) == 1


def test_a_meeting_in_flight_is_not_started_twice(caplog):
    gate = asyncio.Event()
    writer = FakeMeetingWriter(VILLAGE_LINES, gate=gate)
    bridge = FakeBridge()
    handler = _handler(writer, bridge)

    async def scenario() -> None:
        first = asyncio.create_task(handler(_village_event()))
        # One turn lets the first call reach the writer and wait on the gate.
        await asyncio.sleep(0)
        with caplog.at_level(logging.INFO):
            await handler(_village_event())
        gate.set()
        await first

    asyncio.run(scenario())

    assert len(writer.requests) == 1
    assert len(bridge.actions) == 1
    assert "meeting_needed skipped: in_flight" in caplog.text


def test_hourly_cap_skips_the_extra_meeting(caplog):
    writer = FakeMeetingWriter(VILLAGE_LINES)
    bridge = FakeBridge()
    handler = _handler(writer, bridge, meetings_per_hour=1)

    with caplog.at_level(logging.INFO):
        _run(handler, _village_event("meet_01HZX8K2M9"))
        _run(handler, _village_event("meet_01HZX8K2MA"))

    assert len(writer.requests) == 1
    assert len(bridge.actions) == 1
    assert "meeting_needed skipped: hourly_cap" in caplog.text


def test_hourly_cap_frees_up_after_an_hour():
    now = [1000.0]
    writer = FakeMeetingWriter(VILLAGE_LINES)
    handler = _handler(writer, FakeBridge(), clock=lambda: now[0], meetings_per_hour=1)

    _run(handler, _village_event("meet_01HZX8K2M9"))
    now[0] += 3600.0
    _run(handler, _village_event("meet_01HZX8K2MA"))

    assert len(writer.requests) == 2


def test_writer_failure_sends_nothing_and_does_not_raise(caplog):
    writer = FakeMeetingWriter(error=RuntimeError("provider exploded"))
    bridge = FakeBridge()

    with caplog.at_level(logging.WARNING):
        _run(_handler(writer, bridge), _village_event())

    assert bridge.actions == []
    assert "meeting meet_01HZX8K2M9 writer failed: RuntimeError" in caplog.text
    assert "provider exploded" not in caplog.text


def test_no_mod_connected_sends_nothing_and_does_not_raise():
    bridge = FakeBridge(error=BridgeUnavailable())

    _run(_handler(FakeMeetingWriter(VILLAGE_LINES), bridge), _village_event())

    assert len(bridge.actions) == 1


def test_mod_refusing_the_talk_is_logged_not_raised(caplog):
    bridge = FakeBridge(status="failed")

    with caplog.at_level(logging.INFO):
        _run(_handler(FakeMeetingWriter(VILLAGE_LINES), bridge), _village_event())

    assert "deliver_meeting not stored: failed" in caplog.text


def test_the_scheme_reaches_the_prompt_as_the_plan_and_the_post():
    # Affinity 62 is a liked band, so the plan may be said; the question names the general.
    event = _event(
        topics=["opening", "village", "question", "closing"],
        village={"x": 120, "z": -340},
        scheme="legion",
    )
    lines = [
        "Luciano, sit down, we need to talk.",
        "The village at 120, -340 is worth a look.",
        "Will you join me as my general?",
        "That is all, you may go.",
    ]
    writer = FakeMeetingWriter(lines)

    _run(_handler(writer, FakeBridge()), event)

    facts = writer.requests[0].messages[3].content
    assert "His plan: the Emerald Empire, built as an empire held by an army" in facts
    assert "as the general, named in the language of the talk" in facts


class FakeBook:
    """Stands in for the Black Book: the (player name, text) notes the world holds."""

    def __init__(self, entries: list[tuple[str, str]]) -> None:
        self._entries = entries

    def book_entries(self) -> list[tuple[str, str]]:
        return self._entries


GOSSIP_LINES = [
    "Luciano, sit down.",
    "Have you heard about Ana? Keep your distance.",
    "That is all, you may go.",
]


def test_gossip_notes_about_the_named_player_reach_the_prompt_only():
    writer = FakeMeetingWriter(GOSSIP_LINES)
    book = FakeBook([("Ana", "stole two emeralds"), ("Bob", "helped at the farm")])

    _run(
        _handler(writer, FakeBridge(), book=book),
        _event(topics=["opening", "gossip", "closing"], gossip_about="Ana"),
    )

    facts = writer.requests[0].messages[3].content
    assert "- stole two emeralds" in facts
    assert "helped at the farm" not in facts


def test_gossip_with_no_notes_written_says_so_and_sends_the_talk():
    writer = FakeMeetingWriter(GOSSIP_LINES)
    bridge = FakeBridge()

    _run(
        _handler(writer, bridge, book=FakeBook([])),
        _event(topics=["opening", "gossip", "closing"], gossip_about="Ana"),
    )

    assert "he has written no notes on them" in writer.requests[0].messages[3].content
    assert len(bridge.actions) == 1


def test_gossip_without_a_book_says_the_notes_do_not_reach_the_talk():
    writer = FakeMeetingWriter(GOSSIP_LINES)

    _run(
        _handler(writer, FakeBridge()),
        _event(topics=["opening", "gossip", "closing"], gossip_about="Ana"),
    )

    assert "no notes on them reach this talk" in writer.requests[0].messages[3].content


def test_the_talk_language_is_read_when_the_talk_is_written():
    writer = FakeMeetingWriter(VILLAGE_LINES)
    current = {"tag": "en"}
    handler = _handler(writer, FakeBridge(), language=lambda: current["tag"])
    current["tag"] = "pt-BR"

    _run(handler, _village_event())

    assert "pt-BR" in repr(writer.requests[0].messages)
