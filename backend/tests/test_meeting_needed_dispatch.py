"""Dispatch: a meeting_needed event from the mod reaches the meeting handler, on both paths."""

import asyncio
import logging
import threading
from datetime import UTC, datetime
from pathlib import Path

from fastapi.testclient import TestClient
from pydantic import SecretStr
from starlette.datastructures import State

from machiavillager.api.app import create_app
from machiavillager.api.bridge.events import handle_event
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    MeetingNeededData,
    MeetingNeededEvent,
)
from machiavillager.infrastructure.settings import Settings, get_settings

TOKEN = "test-bridge-token-0123456789"
HELLO = '{"v": 1, "type": "hello", "mod_version": "0.1.0", "protocol": 1}'
EXAMPLE_EVENT = (
    Path(__file__).resolve().parents[2]
    / "shared"
    / "examples"
    / "valid"
    / "event_meeting_needed.json"
)


class FakeMeetingHandler:
    """Records each event it is given, like the real handler would receive it."""

    def __init__(self) -> None:
        self.events: list[MeetingNeededEvent] = []
        # Set when an event arrives, so a test on another thread can wait for it.
        self.received = threading.Event()

    async def __call__(self, event: MeetingNeededEvent) -> None:
        self.events.append(event)
        self.received.set()


def _state(handler: FakeMeetingHandler | None) -> State:
    state = State()
    state.dev_endpoints = False
    state.dev_echo = False
    state.handle_player_chat = None
    state.handle_lines_needed = None
    state.handle_meeting_needed = handler
    return state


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


def _handle(event: MeetingNeededEvent, state: State) -> None:
    async def run() -> None:
        await handle_event(event, state)
        # The meeting runs as its own task, so one turn of the loop lets it start.
        await asyncio.sleep(0)

    asyncio.run(run())


def test_meeting_needed_reaches_the_meeting_handler(caplog):
    handler = FakeMeetingHandler()
    event = _meeting_event()

    with caplog.at_level(logging.INFO):
        _handle(event, _state(handler))

    assert handler.events == [event]
    assert "meeting_needed event_id=evt_test00000002 topics=2" in caplog.text


def test_meeting_needed_without_a_handler_is_only_logged(caplog):
    with caplog.at_level(logging.INFO):
        _handle(_meeting_event(), _state(None))

    assert "meeting_needed event_id=evt_test00000002 topics=2" in caplog.text


def test_meeting_needed_sent_over_the_socket_reaches_the_meeting_handler():
    handler = FakeMeetingHandler()
    # No `with`: the lifespan is skipped, so the handler set below is the one the socket uses.
    settings = Settings(
        _env_file=None, bridge_token=SecretStr(TOKEN), groq_api_key="fake-key-for-tests"
    )
    app = create_app(settings)
    # The bridge route reads its token through get_settings, so the test settings go there too.
    app.dependency_overrides[get_settings] = lambda: settings
    app.state.handle_meeting_needed = handler
    client = TestClient(app)

    with client.websocket_connect("/bridge", headers={"Authorization": f"Bearer {TOKEN}"}) as mod:
        mod.send_text(HELLO)
        mod.receive_text()  # the welcome
        mod.send_text(EXAMPLE_EVENT.read_text(encoding="utf-8"))
        # The socket loop hands the event on without waiting for it, so wait briefly for it here.
        assert handler.received.wait(timeout=2.0)

    assert [event.data.meeting_id for event in handler.events] == ["meet_01HZX8K2M9"]
    assert isinstance(handler.events[0].data, MeetingNeededData)
