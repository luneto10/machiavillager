import asyncio
import json
from pathlib import Path

import pytest
from fakes import FakeBridge, FakeClock
from generate_invalid_examples import VALID_DIR
from test_black_book import FakeBookWriter, _keeper, _settle

from machiavillager.application.handle_informant_report import HandleInformantReport
from machiavillager.application.ports import BridgeUnavailable, Hearsay
from machiavillager.application.world_session import WorldSession
from machiavillager.domain.protocol import InformantReportEvent, parse_message
from machiavillager.infrastructure.world_memory import WorldDatabase


def _report(lines: list[str]) -> InformantReportEvent:
    message = json.loads((VALID_DIR / "event_informant_report.json").read_text(encoding="utf-8"))
    message["data"]["lines"] = lines
    event = parse_message(json.dumps(message))
    assert isinstance(event, InformantReportEvent)
    return event


def test_a_line_is_kept_as_hearsay_from_the_informant(tmp_path: Path):
    db = WorldDatabase(tmp_path / "world.sqlite")

    asyncio.run(HandleInformantReport(db)(_report(["I hate\nhis taxes."])))

    assert db.hearsay("Luciano") == [Hearsay("Your informant", 'said: "I hate his taxes."')]


def test_it_survives_a_restart_and_a_wipe_clears_it(tmp_path: Path):
    path = tmp_path / "world.sqlite"
    first = WorldDatabase(path)
    asyncio.run(HandleInformantReport(first)(_report(["Down with him."])))
    first.close()

    reopened = WorldDatabase(path)

    assert len(reopened.hearsay("Luciano")) == 1
    reopened.wipe()
    assert reopened.hearsay("Luciano") == []


def test_the_same_words_heard_twice_are_one_note(tmp_path: Path):
    db = WorldDatabase(tmp_path / "world.sqlite")
    handle = HandleInformantReport(db)

    asyncio.run(handle(_report(["Down with him."])))
    asyncio.run(handle(_report(["Down with him."])))

    assert len(db.hearsay("Luciano")) == 1


def test_the_longest_chat_line_is_cut_to_fit_a_note(tmp_path: Path):
    db = WorldDatabase(tmp_path / "world.sqlite")

    asyncio.run(HandleInformantReport(db)(_report(["x" * 256])))

    assert len(db.hearsay("Luciano")) == 1


def test_the_black_book_page_can_use_what_was_overheard(tmp_path: Path):
    writer = FakeBookWriter()
    keeper, db = _keeper(tmp_path, writer, FakeBridge(), FakeClock(), every=1)

    async def run() -> None:
        handle = HandleInformantReport(db, on_activity=keeper.note)
        await handle(_report(["Meet me by the river."]))
        await _settle()

    asyncio.run(run())

    data = writer.calls[0][-1].content
    assert "Your informant said they said: &quot;Meet me by the river.&quot;" in data


class _Judge:
    def __init__(self, verdict: str | None) -> None:
        self.verdict = verdict

    async def judge(self, lines: list[str]) -> str | None:
        return self.verdict


class _Bridge:
    def __init__(self) -> None:
        self.sent: list = []

    async def request(self, action):
        self.sent.append(action)
        raise BridgeUnavailable


@pytest.mark.parametrize("verdict", ["refuse", "agree"])
def test_a_leaning_report_is_told_to_the_mod(verdict: str) -> None:
    bridge = _Bridge()
    handle = HandleInformantReport(
        WorldSession(),
        judge=_Judge(verdict),
        bridge=bridge,
        new_request_id=lambda: "act_1234567890",
    )

    asyncio.run(handle(_report(["Down with him."])))

    assert [action.args.verdict for action in bridge.sent] == [verdict]


@pytest.mark.parametrize("verdict", ["unsure", None])
def test_a_report_that_leans_nowhere_sends_nothing(verdict: str | None) -> None:
    bridge = _Bridge()
    handle = HandleInformantReport(
        WorldSession(),
        judge=_Judge(verdict),
        bridge=bridge,
        new_request_id=lambda: "act_1234567890",
    )

    asyncio.run(handle(_report(["Nice weather."])))

    assert bridge.sent == []
