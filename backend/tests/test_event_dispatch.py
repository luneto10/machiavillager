"""Dispatch: each event the mod sends reaches its handler, both directly and over the socket."""

import asyncio
import logging
import threading
from collections.abc import Callable
from dataclasses import replace
from datetime import UTC, datetime
from pathlib import Path
from typing import Any, NamedTuple
from uuid import UUID

import pytest
from fakes import HELLO, TOKEN, make_services
from fastapi.testclient import TestClient
from pydantic import SecretStr

from machiavillager.api.app import create_app
from machiavillager.api.bridge.events import handle_event
from machiavillager.api.services import Services
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    GameEventData,
    GameEventEvent,
    LinesNeededData,
    LinesNeededEvent,
    MeetingNeededData,
    MeetingNeededEvent,
    MeetingReplyData,
    MeetingReplyEvent,
)
from machiavillager.infrastructure.settings import Settings, get_settings

EXAMPLES_DIR = Path(__file__).resolve().parents[2] / "shared" / "examples" / "valid"


class FakeHandler:
    """Records each event it is given, like the real handler would receive it."""

    def __init__(self) -> None:
        self.events: list[Any] = []
        # Set when an event arrives, so a test on another thread can wait for it.
        self.received = threading.Event()

    async def __call__(self, event: Any) -> None:
        self.events.append(event)
        self.received.set()


class Case(NamedTuple):
    """What one event type needs in each dispatch test."""

    attr: str  # the Services field that holds this event's handler
    make_event: Callable[[], Any]
    log_line: str  # what the log says when the event arrives
    example: str  # the shared example the socket test sends
    data_type: type  # the data class the handler must receive
    sent_field: Callable[[Any], Any]  # the field the socket test checks
    sent_values: list[Any]  # what that field must hold


def _lines_event() -> LinesNeededEvent:
    return LinesNeededEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_test00000001",
        event="lines_needed",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=LinesNeededData(kind="hint", phase="seeds", mood="bored"),
    )


def _meeting_event() -> MeetingNeededEvent:
    return MeetingNeededEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_test00000002",
        event="meeting_needed",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=MeetingNeededData(
            meeting_id="meet_test00000002",
            player_name="Luciano",
            phase="seeds",
            mood="calm",
            affinity=62,
            independence=40,
            stance="undecided",
            topics=["opening", "closing"],
        ),
    )


def _reply_event() -> MeetingReplyEvent:
    return MeetingReplyEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_test00000003",
        event="meeting_reply",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=MeetingReplyData(
            meeting_id="meet_test00000003",
            player_name="Luciano",
            phase="regime",
            mood="calm",
            affinity=71,
            independence=30,
            stance="ally",
            text="yes",
            talk=["Sit down, Luciano."],
        ),
    )


def _game_event() -> GameEventEvent:
    return GameEventEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_test00000004",
        event="game_event",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=GameEventData(
            player_uuid=UUID("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"),
            player_name="Luciano",
            kind="hit",
        ),
    )


CASES = {
    "lines_needed": Case(
        attr="handle_lines_needed",
        make_event=_lines_event,
        log_line="lines_needed event_id=evt_test00000001 kind=hint",
        example="event_lines_needed.json",
        data_type=LinesNeededData,
        sent_field=lambda event: event.data.kind,
        sent_values=["hint"],
    ),
    "meeting_needed": Case(
        attr="handle_meeting_needed",
        make_event=_meeting_event,
        log_line="meeting_needed event_id=evt_test00000002 topics=2",
        example="event_meeting_needed.json",
        data_type=MeetingNeededData,
        sent_field=lambda event: event.data.meeting_id,
        sent_values=["meet_01HZX8K2M9"],
    ),
    "meeting_reply": Case(
        attr="handle_meeting_reply",
        make_event=_reply_event,
        log_line="meeting_reply event_id=evt_test00000003 talk=1",
        example="event_meeting_reply.json",
        data_type=MeetingReplyData,
        sent_field=lambda event: event.data.meeting_id,
        sent_values=["meet_01HZX8K2N6"],
    ),
    "game_event": Case(
        attr="handle_game_event",
        make_event=_game_event,
        log_line="game_event event_id=evt_test00000004 kind=hit",
        example="game_event_hit.json",
        data_type=GameEventData,
        sent_field=lambda event: event.data.kind,
        sent_values=["hit"],
    ),
}


def _services(attr: str, handler: FakeHandler | None) -> Services:
    # Only the handler under test is set; the others stay None, so nothing else reaches it.
    return make_services(**{attr: handler})


def _handle(event: Any, services: Services) -> None:
    async def run() -> None:
        await handle_event(event, services)
        # The handler runs as its own task, so one turn of the loop lets it start.
        await asyncio.sleep(0)

    asyncio.run(run())


@pytest.mark.parametrize("case", list(CASES.values()), ids=list(CASES))
def test_event_reaches_its_handler(case: Case, caplog):
    handler = FakeHandler()
    event = case.make_event()

    with caplog.at_level(logging.INFO):
        _handle(event, _services(case.attr, handler))

    assert handler.events == [event]
    assert case.log_line in caplog.text


@pytest.mark.parametrize("case", list(CASES.values()), ids=list(CASES))
def test_event_without_a_handler_is_only_logged(case: Case, caplog):
    with caplog.at_level(logging.INFO):
        _handle(case.make_event(), _services(case.attr, None))

    assert case.log_line in caplog.text


@pytest.mark.parametrize("case", list(CASES.values()), ids=list(CASES))
def test_event_sent_over_the_socket_reaches_its_handler(case: Case):
    handler = FakeHandler()
    # No `with`: the lifespan is skipped, so the handler set below is the one the socket uses.
    settings = Settings(
        _env_file=None, bridge_token=SecretStr(TOKEN), groq_api_key="fake-key-for-tests"
    )
    app = create_app(settings)
    # The bridge route reads its token through get_settings, so the test settings go there too.
    app.dependency_overrides[get_settings] = lambda: settings
    # Opening a world would ask the real model for its story, so the world is left closed.
    app.state.services = replace(
        app.state.services, on_world=lambda world: None, **{case.attr: handler}
    )
    client = TestClient(app)

    with client.websocket_connect("/bridge", headers={"Authorization": f"Bearer {TOKEN}"}) as mod:
        mod.send_text(HELLO)
        mod.receive_text()  # the welcome
        mod.send_text((EXAMPLES_DIR / case.example).read_text(encoding="utf-8"))
        # The socket loop hands the event on without waiting for it, so wait briefly for it here.
        assert handler.received.wait(timeout=2.0)

    assert [case.sent_field(event) for event in handler.events] == case.sent_values
    assert isinstance(handler.events[0].data, case.data_type)
