import asyncio
from pathlib import Path

from machiavillager.application.prompt_builder import ConversationLine, PromptMessage
from machiavillager.application.rolling_summary import SUMMARY_BATCH, RollingSummary
from machiavillager.application.summary_prompt import MAX_SUMMARY_LENGTH
from machiavillager.infrastructure.world_memory import WorldDatabase

KEY = "player:7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"
# The prompt keeps 20 lines, so the first 10 lines of 30 are the first batch.
WINDOW = 20
SUMMARY = "He is loyal. He owes me a pie."


class FakeSummaryWriter:
    """Stands in for the summary model. Records each call; can hold until a test releases it."""

    has_models = True

    def __init__(
        self,
        text: str | None = SUMMARY,
        gate: asyncio.Event | None = None,
        error: Exception | None = None,
    ) -> None:
        self._text = text
        self._gate = gate
        self._error = error
        self.calls: list[list[PromptMessage]] = []

    async def write_summary(self, messages: list[PromptMessage]) -> str | None:
        self.calls.append(messages)
        if self._gate is not None:
            await self._gate.wait()
        if self._error is not None:
            raise self._error
        return self._text


def _add_lines(db: WorldDatabase, keeper: RollingSummary | None, count: int, start: int = 0):
    """Add chat lines one by one, noting each as the handlers do after a line is kept."""

    for number in range(start, start + count):
        db.append(KEY, ConversationLine("Luciano", f"line {number}", from_npc=False))
        if keeper is not None:
            keeper.note(KEY, "Luciano")


async def _settle() -> None:
    # The fakes never suspend, so a few turns of the loop let any started write finish.
    for _ in range(5):
        await asyncio.sleep(0)


def _db(tmp_path: Path) -> WorldDatabase:
    return WorldDatabase(tmp_path / "summary.sqlite")


def test_no_write_below_a_batch_of_older_lines(tmp_path: Path):
    writer = FakeSummaryWriter()
    db = _db(tmp_path)
    keeper = RollingSummary(writer, db)

    async def run() -> None:
        # 29 lines leave 9 outside the window: one short of a batch.
        _add_lines(db, keeper, WINDOW + SUMMARY_BATCH - 1)
        await _settle()

    asyncio.run(run())

    assert writer.calls == []


def test_the_batch_is_written_once_it_is_full(tmp_path: Path):
    writer = FakeSummaryWriter()
    db = _db(tmp_path)
    keeper = RollingSummary(writer, db)

    async def run() -> None:
        _add_lines(db, keeper, WINDOW + SUMMARY_BATCH)
        await _settle()

    asyncio.run(run())

    assert len(writer.calls) == 1
    assert db.summary(KEY) == (SUMMARY, SUMMARY_BATCH)


def test_only_one_write_is_in_flight_at_a_time(tmp_path: Path):
    async def run() -> None:
        gate = asyncio.Event()
        writer = FakeSummaryWriter(gate=gate)
        db = _db(tmp_path)
        keeper = RollingSummary(writer, db)

        _add_lines(db, keeper, WINDOW + SUMMARY_BATCH)
        await _settle()
        # More lines arrive while the first write waits, so a second batch is ready but held back.
        _add_lines(db, keeper, 10, start=WINDOW + SUMMARY_BATCH)
        await _settle()
        assert len(writer.calls) == 1

        gate.set()
        await _settle()
        assert db.summary(KEY) is not None

    asyncio.run(run())


def test_the_next_batch_reads_only_lines_after_the_saved_one(tmp_path: Path):
    writer = FakeSummaryWriter()
    db = _db(tmp_path)
    keeper = RollingSummary(writer, db)

    async def run() -> None:
        _add_lines(db, keeper, WINDOW + SUMMARY_BATCH)
        await _settle()
        _add_lines(db, keeper, SUMMARY_BATCH, start=WINDOW + SUMMARY_BATCH)
        await _settle()

    asyncio.run(run())

    second = writer.calls[1][-1].content
    # The first batch was lines 0 to 9, so the second starts at line 10 and sends the old summary.
    assert "Luciano: line 10" in second
    assert "Luciano: line 9" not in second
    assert f"<previous>\n{SUMMARY}\n</previous>" in second


def test_the_saved_summary_is_clamped(tmp_path: Path):
    db = _db(tmp_path)
    keeper = RollingSummary(FakeSummaryWriter(text="word " * 300), db)

    async def run() -> None:
        _add_lines(db, keeper, WINDOW + SUMMARY_BATCH)
        await _settle()

    asyncio.run(run())

    saved = db.summary(KEY)
    assert saved is not None
    assert len(saved[0]) <= MAX_SUMMARY_LENGTH


def test_a_writer_with_no_answer_saves_nothing(tmp_path: Path):
    db = _db(tmp_path)
    keeper = RollingSummary(FakeSummaryWriter(text=None), db)

    async def run() -> None:
        _add_lines(db, keeper, WINDOW + SUMMARY_BATCH)
        await _settle()

    asyncio.run(run())

    assert db.summary(KEY) is None


def test_no_writer_means_nothing_is_written_or_read(tmp_path: Path):
    db = _db(tmp_path)
    keeper = RollingSummary(None, db)

    async def run() -> None:
        _add_lines(db, keeper, WINDOW + SUMMARY_BATCH)
        await _settle()

    asyncio.run(run())

    assert db.summary(KEY) is None


def test_an_unexpected_writer_error_does_not_escape_the_task(tmp_path: Path):
    db = _db(tmp_path)
    keeper = RollingSummary(FakeSummaryWriter(error=RuntimeError("socket broke")), db)

    async def run() -> None:
        _add_lines(db, keeper, WINDOW + SUMMARY_BATCH)
        await _settle()

    asyncio.run(run())

    assert db.summary(KEY) is None
