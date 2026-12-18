import asyncio
from collections.abc import Callable
from pathlib import Path

from fakes import FakeBridge, FakeClock

from machiavillager.application.black_book import BlackBookKeeper
from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.ports import BridgeUnavailable
from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.protocol import DeliverBlackBookAction
from machiavillager.infrastructure.world_memory import WorldDatabase

PERSONA = "Intro.\n## Phase: seeds\nSeeds text.\n## Phase: partner\nPartner text.\n"
PLAYER = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"
OTHER = "1a2b3c4d-0000-4000-8000-000000000002"
ENTRY = "He is mine."


class FakeBookWriter:
    """Stands in for the book model. Records each call; can hold until a test releases it."""

    has_models = True

    def __init__(self, text: str | None = ENTRY, gate: asyncio.Event | None = None) -> None:
        self._text = text
        self._gate = gate
        self.calls: list[list[PromptMessage]] = []

    async def write_entry(self, messages: list[PromptMessage]) -> str | None:
        self.calls.append(messages)
        if self._gate is not None:
            await self._gate.wait()
        return self._text


def _keeper(
    tmp_path: Path,
    writer: FakeBookWriter,
    bridge: FakeBridge,
    clock: FakeClock,
    *,
    every: int = 6,
    min_seconds: float = 300.0,
    language: Callable[[], str] = lambda: "en",
) -> tuple[BlackBookKeeper, WorldDatabase]:
    db = WorldDatabase(tmp_path / "book.sqlite")
    keeper = BlackBookKeeper(
        writer,
        bridge,
        db,
        db,
        ConversationStore(),
        lambda: PERSONA,
        clock,
        lambda: "act_test00000001",
        language=language,
        profanity=lambda: "mild",
        every=every,
        min_seconds=min_seconds,
    )
    return keeper, db


def _notes(keeper: BlackBookKeeper, count: int, player: str = PLAYER) -> None:
    for _ in range(count):
        keeper.note(player, "Luciano", "seeds")


async def _settle() -> None:
    # The fakes never suspend, so a few turns of the loop let any started write finish.
    for _ in range(5):
        await asyncio.sleep(0)


def test_no_write_before_the_batch_is_full(tmp_path: Path):
    writer = FakeBookWriter()
    keeper, _ = _keeper(tmp_path, writer, FakeBridge(), FakeClock())

    async def run() -> None:
        _notes(keeper, 5)
        await _settle()

    asyncio.run(run())

    assert writer.calls == []


def test_the_sixth_note_writes_one_entry(tmp_path: Path):
    writer = FakeBookWriter()
    keeper, db = _keeper(tmp_path, writer, FakeBridge(), FakeClock())

    async def run() -> None:
        _notes(keeper, 6)
        await _settle()

    asyncio.run(run())

    assert len(writer.calls) == 1
    assert db.book_entries() == [("Luciano", ENTRY)]


def test_no_second_write_within_min_seconds_then_one_after(tmp_path: Path):
    clock = FakeClock(now=1000.0)
    writer = FakeBookWriter()
    keeper, _ = _keeper(tmp_path, writer, FakeBridge(), clock)

    async def run() -> None:
        _notes(keeper, 6)
        await _settle()
        clock.now = 1100.0
        _notes(keeper, 6)
        await _settle()
        assert len(writer.calls) == 1

        clock.now = 1300.0
        _notes(keeper, 1)
        await _settle()

    asyncio.run(run())

    assert len(writer.calls) == 2


def test_only_one_write_is_in_flight_at_a_time(tmp_path: Path):
    async def run() -> None:
        gate = asyncio.Event()
        writer = FakeBookWriter(gate=gate)
        keeper, db = _keeper(tmp_path, writer, FakeBridge(), FakeClock())

        _notes(keeper, 6)
        await _settle()
        _notes(keeper, 6, player=OTHER)
        await _settle()
        assert len(writer.calls) == 1

        gate.set()
        await _settle()
        assert len(db.book_entries()) == 1

    asyncio.run(run())


def test_the_whole_book_is_sent_after_the_entry_is_saved(tmp_path: Path):
    bridge = FakeBridge()
    keeper, db = _keeper(tmp_path, FakeBookWriter(), bridge, FakeClock())
    db.save_book_entry(OTHER, "Ana", "Old news.")

    async def run() -> None:
        _notes(keeper, 6)
        await _settle()

    asyncio.run(run())

    action = bridge.actions[-1]
    assert isinstance(action, DeliverBlackBookAction)
    assert action.action == "deliver_black_book"
    assert [(entry.player_name, entry.text) for entry in action.args.entries] == [
        ("Ana", "Old news."),
        ("Luciano", ENTRY),
    ]


def test_a_missing_mod_keeps_the_saved_entry(tmp_path: Path):
    keeper, db = _keeper(
        tmp_path, FakeBookWriter(), FakeBridge(error=BridgeUnavailable("no mod")), FakeClock()
    )

    async def run() -> None:
        _notes(keeper, 6)
        await _settle()

    asyncio.run(run())

    assert db.book_entries() == [("Luciano", ENTRY)]


def test_an_unexpected_bridge_error_does_not_escape_the_task(tmp_path: Path):
    keeper, db = _keeper(
        tmp_path, FakeBookWriter(), FakeBridge(error=RuntimeError("socket broke")), FakeClock()
    )

    async def run() -> None:
        _notes(keeper, 6)
        await _settle()

    asyncio.run(run())

    assert db.book_entries() == [("Luciano", ENTRY)]


def test_a_writer_with_no_answer_writes_nothing(tmp_path: Path):
    bridge = FakeBridge()
    keeper, db = _keeper(tmp_path, FakeBookWriter(text=None), bridge, FakeClock())

    async def run() -> None:
        _notes(keeper, 6)
        await _settle()

    asyncio.run(run())

    assert db.book_entries() == []
    assert bridge.actions == []


def test_a_blank_answer_writes_nothing(tmp_path: Path):
    keeper, db = _keeper(tmp_path, FakeBookWriter(text="   "), FakeBridge(), FakeClock())

    async def run() -> None:
        _notes(keeper, 6)
        await _settle()

    asyncio.run(run())

    assert db.book_entries() == []


def test_the_book_language_is_read_when_the_entry_is_written(tmp_path: Path):
    writer = FakeBookWriter()
    current = {"tag": "en"}
    keeper, _ = _keeper(
        tmp_path, writer, FakeBridge(), FakeClock(), language=lambda: current["tag"]
    )
    current["tag"] = "pt-BR"

    async def run() -> None:
        _notes(keeper, 6)
        await _settle()

    asyncio.run(run())

    assert "pt-BR" in repr(writer.calls[0])
