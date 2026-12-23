import asyncio
from pathlib import Path

from fakes import FakeBridge, FakeClock

from machiavillager.application.gazette import RETRY_SECONDS, GazetteKeeper
from machiavillager.application.ports import BridgeUnavailable, GazetteDraft
from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.application.world_session import WorldSession
from machiavillager.infrastructure.world_memory import WorldDatabase

PERSONA = "Intro.\n## Phase: regime\nRuler text.\n"
DRAFT = GazetteDraft("Bread is up.", "A wall went up.", "Nobody at all.")


class FakeGazetteWriter:
    has_models = True

    def __init__(self, draft: GazetteDraft | None = DRAFT) -> None:
        self._draft = draft
        self.calls: list[list[PromptMessage]] = []

    async def write_edition(self, messages: list[PromptMessage]) -> GazetteDraft | None:
        self.calls.append(messages)
        return self._draft


def _keeper(db, writer, bridge, clock=None, today=5) -> GazetteKeeper:
    return GazetteKeeper(
        writer,
        bridge,
        db,
        lambda: PERSONA,
        lambda: today,
        clock or FakeClock(),
        lambda: "act_test00000001",
        language=lambda: "en",
        profanity=lambda: "mild",
    )


def _check(keeper: GazetteKeeper, phase: str | None = "regime") -> None:
    async def run() -> None:
        keeper.check(phase)
        for _ in range(5):
            await asyncio.sleep(0)

    asyncio.run(run())


def _db(tmp_path: Path, *days: int) -> WorldDatabase:
    db = WorldDatabase(tmp_path / "gazette.sqlite")
    for day in days:
        db.append_chronicle(day, f"event on day {day}")
    return db


def test_a_day_with_events_produces_one_edition_with_one_model_call(tmp_path: Path):
    writer, bridge = FakeGazetteWriter(), FakeBridge()
    keeper = _keeper(_db(tmp_path, 3, 4), writer, bridge)

    _check(keeper)
    _check(keeper)

    assert len(writer.calls) == 1
    args = bridge.actions[0].args
    assert (args.day, args.edition) == (4, 1)
    # With no debts there is no wanted section, whatever the model wrote.
    assert [section.kind for section in args.sections] == ["front", "palace"]


def test_a_quiet_day_produces_none(tmp_path: Path):
    writer = FakeGazetteWriter()

    _check(_keeper(_db(tmp_path), writer, FakeBridge()))

    assert writer.calls == []


def test_nothing_is_written_before_he_rules(tmp_path: Path):
    writer = FakeGazetteWriter()
    keeper = _keeper(_db(tmp_path, 4), writer, FakeBridge())

    _check(keeper, "proposal")
    _check(keeper, None)

    assert writer.calls == []


def test_an_edition_that_found_no_mod_is_sent_later_without_a_new_call(tmp_path: Path):
    writer = FakeGazetteWriter()
    db = _db(tmp_path, 4)
    offline = FakeBridge(error=BridgeUnavailable())
    keeper = _keeper(db, writer, offline)
    _check(keeper)
    offline._error = None

    _check(keeper)

    assert len(writer.calls) == 1
    assert [action.args.edition for action in offline.actions] == [1, 1]


def test_a_failed_write_waits_before_asking_again(tmp_path: Path):
    writer, clock = FakeGazetteWriter(draft=None), FakeClock()
    keeper = _keeper(_db(tmp_path, 4), writer, FakeBridge(), clock)
    _check(keeper)
    _check(keeper)
    assert len(writer.calls) == 1

    clock.now += RETRY_SECONDS
    _check(keeper)

    assert len(writer.calls) == 2


def test_editions_are_numbered_and_a_wipe_starts_over(tmp_path: Path):
    db = _db(tmp_path, 3)
    assert db.save_gazette(3) == 1
    assert db.save_gazette(4) == 2

    db.wipe()

    assert db.save_gazette(0) == 1


def test_a_world_that_closes_while_writing_sends_nothing(tmp_path: Path):
    session, bridge = WorldSession(), FakeBridge()
    session.attach(_db(tmp_path, 4))

    class ClosingWriter(FakeGazetteWriter):
        async def write_edition(self, messages: list[PromptMessage]) -> GazetteDraft | None:
            session.attach(None)
            return DRAFT

    keeper = _keeper(session, ClosingWriter(), bridge)

    _check(keeper)

    assert bridge.actions == []
    assert keeper._unsent is None


def test_the_paper_names_the_traitor_whatever_the_model_wrote(tmp_path: Path):
    db = WorldDatabase(tmp_path / "gazette.sqlite")
    db.append_chronicle(4, "Ana was declared a traitor to the Empire.")
    bridge = FakeBridge()

    _check(_keeper(db, FakeGazetteWriter(), bridge))

    assert bridge.actions[0].args.sections[-1].text == "TRAITOR: Ana."
