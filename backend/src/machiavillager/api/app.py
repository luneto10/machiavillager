import logging
import time
from collections.abc import Callable
from typing import Protocol

from fastapi import FastAPI

from machiavillager import __version__
from machiavillager.api.bridge import ModConnections, router
from machiavillager.api.bridge.ids import new_request_id
from machiavillager.api.bridge.requests import ModGameBridge, PendingRequests
from machiavillager.api.dev import router as dev_router
from machiavillager.api.services import Services
from machiavillager.application.black_book import BlackBookKeeper
from machiavillager.application.conversation_store import ConversationStore, player_key
from machiavillager.application.diary import DiaryKeeper
from machiavillager.application.game_settings import GameSettings
from machiavillager.application.gazette import GazetteKeeper
from machiavillager.application.handle_game_event import HandleGameEvent
from machiavillager.application.handle_informant_report import HandleInformantReport
from machiavillager.application.handle_lines_needed import HandleLinesNeeded
from machiavillager.application.handle_meeting_needed import HandleMeetingNeeded
from machiavillager.application.handle_meeting_reply import HandleMeetingReply
from machiavillager.application.handle_player_chat import HandlePlayerChat
from machiavillager.application.player_thread import PlayerThread
from machiavillager.application.ports import (
    BookStore,
    DiaryStore,
    GameBridge,
    GazetteStore,
    MemoryStore,
    StoryStore,
    SummaryStore,
)
from machiavillager.application.rolling_summary import RollingSummary
from machiavillager.application.soldier_naming import HandleSoldierRecruited
from machiavillager.application.story_seed import StoryKeeper
from machiavillager.application.story_seed_prompt import with_story
from machiavillager.application.world_session import WorldSession
from machiavillager.domain.debt_rules import item_words
from machiavillager.infrastructure.llm_batch_writer import LlmBatchWriter
from machiavillager.infrastructure.llm_book_writer import LlmBookWriter
from machiavillager.infrastructure.llm_diary_writer import LlmDiaryWriter
from machiavillager.infrastructure.llm_gazette_writer import LlmGazetteWriter
from machiavillager.infrastructure.llm_meeting_reply_writer import LlmMeetingReplyWriter
from machiavillager.infrastructure.llm_meeting_writer import LlmMeetingWriter
from machiavillager.infrastructure.llm_overheard_judge import LlmOverheardJudge
from machiavillager.infrastructure.llm_soldier_namer import LlmSoldierNamer
from machiavillager.infrastructure.llm_story_writer import LlmStoryWriter
from machiavillager.infrastructure.llm_summary_writer import LlmSummaryWriter
from machiavillager.infrastructure.llm_writer import LlmLineWriter
from machiavillager.infrastructure.persona import read_persona
from machiavillager.infrastructure.settings import Settings, get_settings
from machiavillager.infrastructure.world_memory import WorldDatabase, open_world

# Same shape as uvicorn's own lines, so app and server logs read alike.
LOG_FORMAT = "%(levelname)s:     %(name)s - %(message)s"
LOG_HANDLER_NAME = "machiavillager"

logger = logging.getLogger(__name__)


def _configure_logging() -> None:
    # Our loggers have no handler of their own, so uvicorn would drop their INFO lines.
    # Configured once: tests call create_app many times, and handlers must not stack.
    logger = logging.getLogger("machiavillager")
    if any(handler.name == LOG_HANDLER_NAME for handler in logger.handlers):
        return
    handler = logging.StreamHandler()
    handler.name = LOG_HANDLER_NAME
    handler.setFormatter(logging.Formatter(LOG_FORMAT))
    logger.addHandler(handler)
    logger.setLevel(logging.INFO)
    # Without this, every line would also reach the root logger and print twice under uvicorn.
    logger.propagate = False


class _ModelWriter(Protocol):
    @property
    def has_models(self) -> bool: ...


def _if_keyed[Handler](
    writer: _ModelWriter, no_key_note: str, build: Callable[[], Handler]
) -> Handler | None:
    """The handler built by `build`, or None, with a note logged, when no model has a key."""

    # One place for the check, so every handler is skipped the same way and the note is logged.
    if not writer.has_models:
        logger.info("no LLM key set: %s", no_key_note)
        return None
    return build()


def _open_requests(world_session: WorldSession) -> list[str]:
    """The requests still open, as exact numbers; a goal with no item tracks nothing."""

    return [
        f"{goal.player or 'someone'}: {goal.paid} of {goal.amount} {item_words(goal.item)}"
        for goal in world_session.active_goals()
        if goal.item is not None
    ]


def _build_black_book(
    settings: Settings,
    bridge: GameBridge,
    memories: MemoryStore,
    book: BookStore,
    chat: ConversationStore,
    game_settings: GameSettings,
    pending: Callable[[], list[str]],
    persona: Callable[[], str],
) -> BlackBookKeeper | None:
    """The keeper that writes his Black Book, or None when no batch model has a key to write it."""

    writer = LlmBookWriter.from_settings(settings)
    return _if_keyed(
        writer,
        "no black book entries are written",
        lambda: BlackBookKeeper(
            writer,
            bridge,
            book,
            memories,
            chat,
            persona,
            time.monotonic,
            new_request_id,
            language=game_settings.language,
            profanity=game_settings.profanity,
            pending=pending,
        ),
    )


def _build_diary(
    settings: Settings,
    bridge: GameBridge,
    diary: DiaryStore,
    game_settings: GameSettings,
    current_day: Callable[[], int | None],
    persona: Callable[[], str],
) -> DiaryKeeper | None:
    """The keeper that writes his Emperor's Diary, or None when no batch model has a key."""

    writer = LlmDiaryWriter.from_settings(settings)
    return _if_keyed(
        writer,
        "no diary entries are written",
        lambda: DiaryKeeper(
            writer,
            bridge,
            diary,
            persona,
            current_day,
            time.monotonic,
            new_request_id,
            language=game_settings.language,
            profanity=game_settings.profanity,
        ),
    )


def _build_gazette(
    settings: Settings,
    bridge: GameBridge,
    store: GazetteStore,
    game_settings: GameSettings,
    current_day: Callable[[], int | None],
    persona: Callable[[], str],
) -> GazetteKeeper | None:
    """The keeper that writes the Gazette of the Empire, or None when no batch model has a key."""

    writer = LlmGazetteWriter.from_settings(settings)
    return _if_keyed(
        writer,
        "no gazette editions are written",
        lambda: GazetteKeeper(
            writer,
            bridge,
            store,
            persona,
            current_day,
            time.monotonic,
            new_request_id,
            language=game_settings.language,
            profanity=game_settings.profanity,
        ),
    )


def _build_soldier_naming(
    settings: Settings, bridge: GameBridge, game_settings: GameSettings
) -> HandleSoldierRecruited | None:
    """The handler that names new soldiers, or None when no batch model has a key."""

    namer = LlmSoldierNamer.from_settings(settings)
    return _if_keyed(
        namer,
        "no soldiers are named",
        lambda: HandleSoldierRecruited(
            namer, bridge, new_request_id, language=game_settings.language
        ),
    )


def _build_story(
    settings: Settings,
    store: StoryStore,
    game_settings: GameSettings,
    persona: Callable[[], str],
) -> StoryKeeper | None:
    """The keeper that writes each world's secret story, or None when no batch model has a key."""

    writer = LlmStoryWriter.from_settings(settings)
    return _if_keyed(
        writer,
        "no world stories are written",
        lambda: StoryKeeper(
            writer, store, persona, time.monotonic, language=game_settings.language
        ),
    )


def _build_rolling_summary(settings: Settings, summaries: SummaryStore) -> RollingSummary | None:
    """The keeper that summarizes older talk, or None when no batch model has a key to write it."""

    writer = LlmSummaryWriter.from_settings(settings)
    return _if_keyed(
        writer,
        "no rolling summaries are written",
        lambda: RollingSummary(writer, summaries),
    )


def _on_activity(
    black_book: BlackBookKeeper | None,
    rolling: RollingSummary | None,
    diary: DiaryKeeper | None,
    story: StoryKeeper | None,
    gazette: GazetteKeeper | None,
) -> Callable[[str, str, str | None], None] | None:
    """One hook for every kept line: the Black Book counts it, the summary updates when due, and
    the diary writes a finished day when one is waiting, and so does the Gazette while he rules."""

    if (
        black_book is None
        and rolling is None
        and diary is None
        and story is None
        and gazette is None
    ):
        return None

    def on_activity(player_uuid: str, name: str, phase: str | None) -> None:
        if black_book is not None:
            black_book.note(player_uuid, name, phase)
        if rolling is not None:
            rolling.note(player_key(player_uuid), name)
        if diary is not None:
            diary.check()
        if story is not None:
            story.check()
        if gazette is not None:
            gazette.check(phase)

    return on_activity


def _build_player_chat(
    settings: Settings,
    bridge: GameBridge,
    writer: LlmLineWriter,
    store: ConversationStore,
    memories: MemoryStore,
    summaries: SummaryStore,
    on_activity: Callable[[str, str, str | None], None] | None,
    game_settings: GameSettings,
    persona: Callable[[], str],
) -> HandlePlayerChat | None:
    """The AI reply to player chat, or None when no model has a key to write it."""

    return _if_keyed(
        writer,
        "player chat gets no AI reply",
        lambda: HandlePlayerChat(
            writer,
            bridge,
            store,
            persona,
            game_settings.profanity,
            new_request_id,
            time.monotonic,
            # Dev only: replies say which model wrote them, and the dev routes are the only switch.
            show_model=settings.dev_endpoints,
            memories=memories,
            on_activity=on_activity,
            summaries=summaries,
            language=game_settings.language,
        ),
    )


def _build_lines_needed(
    settings: Settings, bridge: GameBridge, game_settings: GameSettings
) -> HandleLinesNeeded | None:
    """The batch handler for lines_needed, or None when no batch model has a key to write it."""

    writer = LlmBatchWriter.from_settings(settings, game_settings)
    return _if_keyed(
        writer,
        "no line batches are written",
        lambda: HandleLinesNeeded(
            writer,
            bridge,
            new_request_id,
            time.monotonic,
            batches_per_hour=settings.lines_batches_per_hour,
            refresh_seconds=settings.lines_refresh_seconds,
            retry_seconds=settings.lines_retry_seconds,
        ),
    )


def _build_meeting_needed(
    settings: Settings,
    bridge: GameBridge,
    game_settings: GameSettings,
    book: BookStore,
    memories: MemoryStore,
    persona: Callable[[], str],
    thread: PlayerThread,
) -> HandleMeetingNeeded | None:
    """The meeting handler, or None when no main-chain model has a key to write a talk."""

    writer = LlmMeetingWriter.from_settings(settings)
    return _if_keyed(
        writer,
        "no meeting scripts are written",
        lambda: HandleMeetingNeeded(
            writer,
            bridge,
            new_request_id,
            persona,
            time.monotonic,
            language=game_settings.language,
            profanity=game_settings.profanity,
            meetings_per_hour=settings.meetings_per_hour,
            book=book,
            memories=memories,
            thread=thread,
        ),
    )


def _build_meeting_reply(
    settings: Settings,
    bridge: GameBridge,
    game_settings: GameSettings,
    persona: Callable[[], str],
    thread: PlayerThread,
) -> HandleMeetingReply | None:
    """The handler for a player's reply to the closing question, or None when no model has a key."""

    writer = LlmMeetingReplyWriter.from_settings(settings)
    return _if_keyed(
        writer,
        "no meeting replies are written",
        lambda: HandleMeetingReply(
            writer,
            bridge,
            new_request_id,
            persona,
            time.monotonic,
            language=game_settings.language,
            profanity=game_settings.profanity,
            replies_per_hour=settings.meeting_replies_per_hour,
            thread=thread,
        ),
    )


def create_app(settings: Settings | None = None) -> FastAPI:
    _configure_logging()
    # Read once, here: the dev routes are mounted or absent for the whole app, never per request.
    effective = settings if settings is not None else get_settings()
    app = FastAPI(title="Machiavillager", version=__version__)

    # One slot for the single mod. On app.state so every app, including each test's, has its own.
    connections = ModConnections()
    pending = PendingRequests()
    app.state.mod_connections = connections
    app.state.pending_requests = pending
    game_bridge = ModGameBridge(connections, pending)
    writer = LlmLineWriter.from_settings(effective)
    # Starts at the server defaults; the mod's hello and settings_changed change it in game.
    game_settings = GameSettings(effective.lines_language, effective.profanity)

    # One chat store for the app. Each hello attaches the world's database to it.
    chat_store = ConversationStore()
    # The notes follow the same swap: each hello attaches the world's notes, and none when closed.
    world_session = WorldSession()
    world_database: WorldDatabase | None = None
    # Every prompt reads him through this: the persona file, then the secret story of this world.
    persona = lambda: with_story(read_persona(), world_session.story_seed())  # noqa: E731

    def on_world(world: str | None) -> None:
        nonlocal world_database
        if world_database is not None:
            world_database.close()
        # Detached first, so a failure in open_world leaves memory only, never a closed file.
        chat_store.attach(None)
        world_session.attach(None)
        world_database = open_world(effective.data_dir, world)
        chat_store.attach(world_database)
        world_session.attach(world_database)
        # A world with no story gets one now; a world that has one keeps it.
        if story is not None:
            story.check()

    # The Black Book counts the talk with each player; the rolling summary follows the same talk.
    black_book = _build_black_book(
        effective,
        game_bridge,
        world_session,
        world_session,
        chat_store,
        game_settings,
        lambda: _open_requests(world_session),
        persona,
    )
    rolling_summary = _build_rolling_summary(effective, world_session)
    diary = _build_diary(
        effective, game_bridge, world_session, game_settings, world_session.last_day, persona
    )
    story = _build_story(effective, world_session, game_settings, persona)
    gazette = _build_gazette(
        effective, game_bridge, world_session, game_settings, world_session.last_day, persona
    )
    on_activity = _on_activity(black_book, rolling_summary, diary, story, gazette)
    # Both meeting handlers share the chat thread and its summary, so a talk is remembered later.
    meeting_thread = PlayerThread(
        chat_store,
        time.monotonic,
        world_session,
        rolling_summary,
    )

    player_chat = _build_player_chat(
        effective,
        game_bridge,
        writer,
        chat_store,
        world_session,
        world_session,
        on_activity,
        game_settings,
        persona,
    )

    # Wipes the saved world and every cache that mirrors it.
    def on_memory_wiped() -> None:
        world_session.wipe()
        chat_store.forget_all()
        if player_chat is not None:
            player_chat.forget_grudges()
        if black_book is not None:
            black_book.forget()
        if diary is not None:
            diary.forget()
        if story is not None:
            story.forget()
        if gazette is not None:
            gazette.forget()

    # Everything handle_event, the welcome and the dev routes read, built once and never changed.
    app.state.services = Services(
        game_bridge=game_bridge,
        llm_writer=writer,
        dev_echo=effective.dev_echo,
        dev_endpoints=effective.dev_endpoints,
        handle_player_chat=player_chat,
        handle_lines_needed=_build_lines_needed(effective, game_bridge, game_settings),
        handle_meeting_needed=_build_meeting_needed(
            effective,
            game_bridge,
            game_settings,
            world_session,
            world_session,
            persona,
            meeting_thread,
        ),
        handle_meeting_reply=_build_meeting_reply(
            effective, game_bridge, game_settings, persona, meeting_thread
        ),
        handle_soldier_recruited=_build_soldier_naming(effective, game_bridge, game_settings),
        # Storing needs no model, so the report is kept even with no key set.
        handle_informant_report=HandleInformantReport(
            world_session,
            on_activity=on_activity,
            judge=LlmOverheardJudge.from_settings(effective),
            bridge=game_bridge,
            new_request_id=new_request_id,
        ),
        handle_game_event=HandleGameEvent(
            chat_store,
            time.monotonic,
            on_activity=on_activity,
            memories=world_session,
            bridge=game_bridge,
            new_request_id=new_request_id,
            language=game_settings.language,
        ),
        on_world=on_world,
        on_memory_wiped=on_memory_wiped,
        game_settings=game_settings,
    )
    app.include_router(router)

    if effective.dev_endpoints:
        app.include_router(dev_router)

    @app.get("/health")
    def health() -> dict[str, str]:
        return {"status": "ok", "version": __version__}

    return app


app = create_app()
