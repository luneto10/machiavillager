"""What the app wires once at startup, held in one typed place instead of loose app.state fields."""

from collections.abc import Awaitable, Callable
from dataclasses import dataclass

from starlette.requests import HTTPConnection

from machiavillager.application.game_settings import GameSettings
from machiavillager.application.handle_game_event import HandleGameEvent
from machiavillager.application.handle_lines_needed import HandleLinesNeeded
from machiavillager.application.handle_meeting_needed import HandleMeetingNeeded
from machiavillager.application.handle_meeting_reply import HandleMeetingReply
from machiavillager.application.handle_player_chat import HandlePlayerChat
from machiavillager.application.ports import GameBridge
from machiavillager.application.soldier_naming import HandleSoldierRecruited
from machiavillager.domain.protocol import InformantReportEvent
from machiavillager.infrastructure.llm_writer import LlmLineWriter


@dataclass(frozen=True)
class Services:
    """The bridge to the mod, the chat writer, the dev switches and each event's handler."""

    game_bridge: GameBridge
    # Held so the dev-only dev_model event can switch its model at run time.
    llm_writer: LlmLineWriter
    # The language and profanity the player chose in the mod; each reader asks it at call time.
    game_settings: GameSettings
    # When on, he repeats each player chat line back instead of answering it.
    dev_echo: bool = False
    # Gates the dev-only model switch and the model list in the welcome.
    dev_endpoints: bool = False
    # A handler is None when no model has a key to write for it; its event is then only logged.
    handle_player_chat: HandlePlayerChat | None = None
    handle_lines_needed: HandleLinesNeeded | None = None
    handle_meeting_needed: HandleMeetingNeeded | None = None
    handle_meeting_reply: HandleMeetingReply | None = None
    handle_game_event: HandleGameEvent | None = None
    handle_soldier_recruited: HandleSoldierRecruited | None = None
    # Nothing uses the informant's report yet (issue #162), so it is only logged.
    handle_informant_report: Callable[[InformantReportEvent], Awaitable[None]] | None = None
    # Called after each hello with the world the mod sent, or None; opens that world's memory.
    on_world: Callable[[str | None], None] = lambda world: None
    # Called when the operator erases his memory of this world; clears the chat, notes and caches.
    on_memory_wiped: Callable[[], None] = lambda: None


def get_services(connection: HTTPConnection) -> Services:
    """The app's services, for a route or a socket. The one place app.state is read for them."""

    services: Services = connection.app.state.services
    return services
