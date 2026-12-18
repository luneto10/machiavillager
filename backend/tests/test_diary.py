import asyncio
from collections.abc import Callable
from pathlib import Path

from fakes import FakeBridge, FakeClock

from machiavillager.application.diary import DAYS_PER_RUN, RETRY_SECONDS, DiaryKeeper
from machiavillager.application.ports import BridgeUnavailable
from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.protocol import DeliverDiaryAction
from machiavillager.infrastructure.world_memory import WorldDatabase

PERSONA = "Intro.\n## Phase: partner\nPartner text.\n"
ENTRY = "Day four. I am well fed."


class FakeDiaryWriter:
    """Stands in for the diary model. Records each call; can answer a fixed text or nothing."""

    has_models = True

    def __init__(self, text: str | None = ENTRY) -> None:
        self._text = text
        self.calls: list[list[PromptMessage]] = []

    async def write_entry(self, messages: list[PromptMessage]) -> str | None:
        self.calls.append(messages)
        return self._text


def _keeper(
    db: WorldDatabase,
    writer: FakeDiaryWriter,
    bridge: FakeBridge,
    clock: FakeClock,
    today: int | None,
) -> DiaryKeeper:
    return DiaryKeeper(
        writer,
        bridge,
        db,
        lambda: PERSONA,
        lambda: today,
        clock,
        lambda: "act_test00000001",
        language=lambda: "en",
        profanity=lambda: "mild",
    )


def _chronicle(db: WorldDatabase, *days: int) -> None:
    for day in days:
        db.append_chronicle(day, f"event on day {day}")


async def _settle() -> None:
    # The fakes never suspend, so a few turns of the loop let any started run finish.
    for _ in range(5):
        await asyncio.sleep(0)


def _run(check: Callable[[], None]) -> None:
    async def run() -> None:
        check()
        await _settle()

    asyncio.run(run())


def test_nothing_is_written_when_no_day_has_events(tmp_path: Path):
    writer = FakeDiaryWriter()
    db = WorldDatabase(tmp_path / "diary.sqlite")
    keeper = _keeper(db, writer, FakeBridge(), FakeClock(), today=5)

    _run(keeper.check)

    assert writer.calls == []


def test_the_current_day_is_not_written_yet(tmp_path: Path):
    writer = FakeDiaryWriter()
    db = WorldDatabase(tmp_path / "diary.sqlite")
    _chronicle(db, 5)
    keeper = _keeper(db, writer, FakeBridge(), FakeClock(), today=5)

    _run(keeper.check)

    assert writer.calls == []


def test_a_finished_day_with_events_gets_one_entry_and_is_sent(tmp_path: Path):
    writer = FakeDiaryWriter()
    bridge = FakeBridge()
    db = WorldDatabase(tmp_path / "diary.sqlite")
    _chronicle(db, 3, 4)
    keeper = _keeper(db, writer, bridge, FakeClock(), today=5)

    _run(keeper.check)

    assert len(writer.calls) == 2
    assert db.diary_entries() == [(3, ENTRY), (4, ENTRY)]
    action = bridge.actions[-1]
    assert isinstance(action, DeliverDiaryAction)
    assert action.action == "deliver_diary"
    assert [(entry.day, entry.text) for entry in action.args.entries] == [(3, ENTRY), (4, ENTRY)]


def test_a_day_already_written_is_skipped(tmp_path: Path):
    writer = FakeDiaryWriter()
    db = WorldDatabase(tmp_path / "diary.sqlite")
    _chronicle(db, 3, 4)
    db.save_diary_entry(3, "Old.")
    keeper = _keeper(db, writer, FakeBridge(), FakeClock(), today=5)

    _run(keeper.check)

    assert len(writer.calls) == 1
    assert db.diary_entries() == [(3, "Old."), (4, ENTRY)]


def test_the_whole_diary_is_sent_including_older_entries(tmp_path: Path):
    bridge = FakeBridge()
    db = WorldDatabase(tmp_path / "diary.sqlite")
    db.save_diary_entry(1, "Earlier.")
    _chronicle(db, 2)
    keeper = _keeper(db, FakeDiaryWriter(), bridge, FakeClock(), today=3)

    _run(keeper.check)

    action = bridge.actions[-1]
    assert [(entry.day, entry.text) for entry in action.args.entries] == [
        (1, "Earlier."),
        (2, ENTRY),
    ]


def test_no_more_than_one_run_is_started_per_pass(tmp_path: Path):
    writer = FakeDiaryWriter()
    db = WorldDatabase(tmp_path / "diary.sqlite")
    _chronicle(db, *range(DAYS_PER_RUN + 3))
    keeper = _keeper(db, writer, FakeBridge(), FakeClock(), today=100)

    _run(keeper.check)

    assert len(writer.calls) == DAYS_PER_RUN


def test_a_failed_write_waits_before_the_next_try(tmp_path: Path):
    writer = FakeDiaryWriter(text=None)
    clock = FakeClock(now=1000.0)
    db = WorldDatabase(tmp_path / "diary.sqlite")
    _chronicle(db, 3)
    keeper = _keeper(db, writer, FakeBridge(), clock, today=5)

    async def run() -> None:
        keeper.check()
        await _settle()
        keeper.check()
        await _settle()
        assert len(writer.calls) == 1

        clock.now = 1000.0 + RETRY_SECONDS
        keeper.check()
        await _settle()

    asyncio.run(run())

    assert len(writer.calls) == 2
    assert db.diary_entries() == []


def test_a_missing_mod_keeps_the_saved_entries(tmp_path: Path):
    db = WorldDatabase(tmp_path / "diary.sqlite")
    _chronicle(db, 3)
    keeper = _keeper(
        db, FakeDiaryWriter(), FakeBridge(error=BridgeUnavailable("no mod")), FakeClock(), today=5
    )

    _run(keeper.check)

    assert db.diary_entries() == [(3, ENTRY)]


def test_an_unexpected_bridge_error_does_not_escape_the_task(tmp_path: Path):
    db = WorldDatabase(tmp_path / "diary.sqlite")
    _chronicle(db, 3)
    keeper = _keeper(
        db,
        FakeDiaryWriter(),
        FakeBridge(error=RuntimeError("socket broke")),
        FakeClock(),
        today=5,
    )

    _run(keeper.check)

    assert db.diary_entries() == [(3, ENTRY)]


def test_no_day_is_written_without_a_known_current_day(tmp_path: Path):
    writer = FakeDiaryWriter()
    db = WorldDatabase(tmp_path / "diary.sqlite")
    _chronicle(db, 3)
    keeper = _keeper(db, writer, FakeBridge(), FakeClock(), today=None)

    _run(keeper.check)

    assert writer.calls == []
