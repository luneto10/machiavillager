import asyncio
from datetime import UTC, datetime
from typing import Any
from uuid import UUID

from fakes import FakeBridge, FakeClock

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.handle_game_event import HandleGameEvent
from machiavillager.application.handle_player_chat import HandlePlayerChat
from machiavillager.application.ports import BridgeUnavailable, Reply
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    GameEventData,
    GameEventEvent,
    PlayerChatData,
    PlayerChatEvent,
)

PERSONA = "Intro.\n## Phase: partner\nPartner text.\n"
PLAYER = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"


class _Writer:
    """Answers every chat line with one fixed line."""

    async def write_reply(self, messages: list[Any], **kwargs: Any) -> Reply:
        return Reply(lines=["Hi."])


def _chat_event() -> PlayerChatEvent:
    return PlayerChatEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_test00000001",
        event="player_chat",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=PlayerChatData(
            player_uuid=UUID(PLAYER), player_name="Luciano", text="hi", addressed="name"
        ),
    )


def _game_event() -> GameEventEvent:
    return GameEventEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_test00000004",
        event="game_event",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=GameEventData(player_uuid=UUID(PLAYER), player_name="Luciano", kind="hit"),
    )


def _chat_handler(bridge: FakeBridge, seen: list[tuple[str, str, str | None]]) -> HandlePlayerChat:
    return HandlePlayerChat(
        _Writer(),
        bridge,
        ConversationStore(),
        lambda: PERSONA,
        lambda: "mild",
        lambda: "act_test00000001",
        FakeClock(),
        on_activity=lambda *args: seen.append(args),
    )


def test_a_sent_reply_reports_the_player_and_no_phase_without_game_state():
    seen: list[tuple[str, str, str | None]] = []

    asyncio.run(_chat_handler(FakeBridge(), seen)(_chat_event()))

    assert seen == [(PLAYER, "Luciano", None)]


def test_a_reply_that_never_reached_the_mod_is_not_reported():
    seen: list[tuple[str, str, str | None]] = []

    asyncio.run(_chat_handler(FakeBridge(error=BridgeUnavailable("no mod")), seen)(_chat_event()))

    assert seen == []


def test_a_game_event_is_reported_with_no_phase():
    seen: list[tuple[str, str, str | None]] = []
    handler = HandleGameEvent(
        ConversationStore(), FakeClock(), on_activity=lambda *args: seen.append(args)
    )

    asyncio.run(handler(_game_event()))

    assert seen == [(PLAYER, "Luciano", None)]
