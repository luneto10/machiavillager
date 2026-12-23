"""What the backend does with each event the mod reports.

The socket loop and the dev routes both call handle_event, so a simulated chat takes the same path
as a real one.
"""

import asyncio
import logging
from collections.abc import Awaitable, Callable, Coroutine
from dataclasses import dataclass
from typing import Any, Final

from machiavillager.api.bridge.ids import new_request_id
from machiavillager.api.services import Services
from machiavillager.application.handle_player_chat import reply_action
from machiavillager.application.ports import BridgeUnavailable, GameBridge
from machiavillager.domain.protocol import (
    MAX_LINE_LENGTH,
    MAX_TIMEOUT_MS,
    DevModelData,
    DevModelEvent,
    GameEventEvent,
    InformantReportEvent,
    LinesNeededEvent,
    MeetingNeededEvent,
    MeetingReplyEvent,
    MemoryWipedEvent,
    ModEvent,
    PlayerChatEvent,
    SettingsChangedData,
    SettingsChangedEvent,
    SoldierRecruitedEvent,
    SpeakAction,
)

logger = logging.getLogger(__name__)

# Marks the echoed line, so a tester can tell the echo from speech the backend really wants.
ECHO_PREFIX: Final = "(echo) "
# The mod paces the line itself, so the longest allowed wait is the safe choice for a test.
ECHO_TIMEOUT_MS: Final = MAX_TIMEOUT_MS
# A handler takes one event and answers it in the background.
Handler = Callable[[Any], Awaitable[None]]
# asyncio keeps only weak references to tasks. This set keeps the reply tasks alive until they end.
_reply_tasks: set[asyncio.Task[None]] = set()


@dataclass(frozen=True)
class _Route:
    """How one event type is logged, answered and reported when its handler fails."""

    # The INFO line for an arrival. Ids and counts only: the chat text is never logged.
    describe: Callable[[Any], str]
    # The handler for this event, or None when the app has none and the event is only logged.
    handler: Callable[[Services], Handler | None]
    # Names the failure in the log: "<failure> failed: <error type>".
    failure: str


def _chat_handler(services: Services) -> Handler | None:
    # The dev echo wins: it is an explicit dev choice, so it never shares the AI reply's path.
    if services.dev_echo:
        return lambda event: _answer_with_echo(event, services.game_bridge)
    return services.handle_player_chat


# Every event that is answered in the background. A new event type is one more entry here.
_ROUTES: Final[dict[type, _Route]] = {
    LinesNeededEvent: _Route(
        lambda event: f"lines_needed event_id={event.event_id} kind={event.data.kind}",
        lambda services: services.handle_lines_needed,
        "lines batch",
    ),
    MeetingNeededEvent: _Route(
        lambda event: f"meeting_needed event_id={event.event_id} topics={len(event.data.topics)}",
        lambda services: services.handle_meeting_needed,
        "meeting script",
    ),
    MeetingReplyEvent: _Route(
        lambda event: f"meeting_reply event_id={event.event_id} talk={len(event.data.talk)}",
        lambda services: services.handle_meeting_reply,
        "meeting reply",
    ),
    PlayerChatEvent: _Route(
        lambda event: f"player_chat event_id={event.event_id} addressed={event.data.addressed}",
        _chat_handler,
        "player chat reply",
    ),
    GameEventEvent: _Route(
        lambda event: f"game_event event_id={event.event_id} kind={event.data.kind}",
        lambda services: services.handle_game_event,
        "game event",
    ),
    SoldierRecruitedEvent: _Route(
        lambda event: f"soldier_recruited event_id={event.event_id} rank={event.data.rank}",
        lambda services: services.handle_soldier_recruited,
        "soldier name",
    ),
    InformantReportEvent: _Route(
        lambda event: f"informant_report event_id={event.event_id} lines={len(event.data.lines)}",
        lambda services: services.handle_informant_report,
        "informant report",
    ),
}


async def handle_event(event: ModEvent, services: Services) -> None:
    """Handle one event from the mod. Returns at once, so the socket loop keeps reading."""

    # The model switch needs no reply and never reaches the chat path, so it returns here.
    if isinstance(event, DevModelEvent):
        _apply_dev_model(event.data, services)
        return

    # Settings need no reply either: the new language and profanity apply from the next line on.
    if isinstance(event, SettingsChangedEvent):
        _apply_settings(event.data, services)
        return

    # The wipe is quick and local, so it runs at once; nothing is sent back.
    if isinstance(event, MemoryWipedEvent):
        services.on_memory_wiped()
        logger.info("memory_wiped: his memory of this world is erased")
        return

    route = _ROUTES[type(event)]
    logger.info("%s", route.describe(event))

    # Written in the background and sent on its own, so no model call blocks the socket loop.
    handler = route.handler(services)
    if handler is not None:
        _spawn(_guarded(handler, event, route.failure))


def _apply_dev_model(data: DevModelData, services: Services) -> None:
    """Dev only: switch the model that answers, or go back to the chain from the environment."""

    # Off unless dev endpoints are on, so a normal run cannot be steered from the game.
    if not services.dev_endpoints:
        logger.info("dev_model ignored: dev endpoints are off")
        return

    pair = data.model if data.op == "set" else None
    try:
        services.llm_writer.use_model(pair)
    except ValueError as error:
        # The reason names the provider or the pair; the key itself is never in the message.
        logger.info("dev_model %s refused: %s", data.op, error)


def _apply_settings(data: SettingsChangedData, services: Services) -> None:
    """Set the language and profanity the player chose in the mod's settings."""

    services.game_settings.apply(data.language, data.profanity)
    logger.info("settings_changed language=%s profanity=%s", data.language, data.profanity)


def _spawn(work: Coroutine[Any, Any, None]) -> None:
    # The reply waits for the mod's status, and that status arrives on the same socket this loop
    # reads. Awaiting it here would deadlock, so it runs as its own task.
    task = asyncio.create_task(work)
    _reply_tasks.add(task)
    task.add_done_callback(_reply_tasks.discard)


async def _guarded(handler: Handler, event: ModEvent, failure: str) -> None:
    """Run a handler as a task that never raises: no handler guards every step it takes."""

    try:
        await handler(event)
    except Exception as error:
        # Only the type name: the error text can hold player words or provider details.
        logger.warning("%s failed: %s", failure, type(error).__name__)


def echo_action(event: PlayerChatEvent) -> SpeakAction:
    """Build the speak action that repeats the player's line back."""

    # Same shape as an AI reply (private stays private, it answers the line), only the text differs.
    line = (ECHO_PREFIX + event.data.text)[:MAX_LINE_LENGTH]
    return reply_action(event, [line], new_request_id())


async def _answer_with_echo(event: PlayerChatEvent, bridge: GameBridge) -> None:
    action = echo_action(event)
    try:
        status = await bridge.request(action)
    except BridgeUnavailable:
        logger.info("dev echo %s not sent: no mod is connected", action.request_id)
        return
    logger.info("dev echo %s finished: %s", action.request_id, status.status)
