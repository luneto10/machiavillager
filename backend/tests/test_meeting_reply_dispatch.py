"""Dispatch: a meeting_reply event from the mod reaches the reply handler, on both paths."""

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
    MeetingReplyData,
    MeetingReplyEvent,
)
from machiavillager.infrastructure.settings import Settings, get_settings

TOKEN = "test-bridge-token-0123456789"
HELLO = '{"v": 1, "type": "hello", "mod_version": "0.1.0", "protocol": 1}'
EXAMPLE_EVENT = (
    Path(__file__).resolve().parents[2]
    / "shared"
    / "examples"
    / "valid"
    / "event_meeting_reply.json"
)


class FakeReplyHandler:
    """Records each event it is given, like the real handler would receive it."""

    def __init__(self) -> None:
        self.events: list[MeetingReplyEvent] = []
        # Set when an event arrives, so a test on another thread can wait for it.
        self.received = threading.Event()

    async def __call__(self, event: MeetingReplyEvent) -> None:
        self.events.append(event)
        self.received.set()


def _state(handler: FakeReplyHandler | None) -> State:
    state = State()
    state.dev_endpoints = False
    state.dev_echo = False
    state.handle_player_chat = None
    state.handle_lines_needed = None
    state.handle_meeting_needed = None
    state.handle_meeting_reply = handler
    return state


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


def _handle(event: MeetingReplyEvent, state: State) -> None:
    async def run() -> None:
        await handle_event(event, state)
        # The reply runs as its own task, so one turn of the loop lets it start.
        await asyncio.sleep(0)

    asyncio.run(run())


def test_meeting_reply_reaches_the_reply_handler(caplog):
    handler = FakeReplyHandler()
    event = _reply_event()

    with caplog.at_level(logging.INFO):
        _handle(event, _state(handler))

    assert handler.events == [event]
    assert "meeting_reply event_id=evt_test00000003 talk=1" in caplog.text


def test_meeting_reply_without_a_handler_is_only_logged(caplog):
    with caplog.at_level(logging.INFO):
        _handle(_reply_event(), _state(None))

    assert "meeting_reply event_id=evt_test00000003 talk=1" in caplog.text


def test_meeting_reply_sent_over_the_socket_reaches_the_reply_handler():
    handler = FakeReplyHandler()
    # No `with`: the lifespan is skipped, so the handler set below is the one the socket uses.
    settings = Settings(
        _env_file=None, bridge_token=SecretStr(TOKEN), groq_api_key="fake-key-for-tests"
    )
    app = create_app(settings)
    # The bridge route reads its token through get_settings, so the test settings go there too.
    app.dependency_overrides[get_settings] = lambda: settings
    app.state.handle_meeting_reply = handler
    client = TestClient(app)

    with client.websocket_connect("/bridge", headers={"Authorization": f"Bearer {TOKEN}"}) as mod:
        mod.send_text(HELLO)
        mod.receive_text()  # the welcome
        mod.send_text(EXAMPLE_EVENT.read_text(encoding="utf-8"))
        # The socket loop hands the event on without waiting for it, so wait briefly for it here.
        assert handler.received.wait(timeout=2.0)

    assert [event.data.meeting_id for event in handler.events] == ["meet_01HZX8K2N6"]
    assert isinstance(handler.events[0].data, MeetingReplyData)
