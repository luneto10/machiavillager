import asyncio
from pathlib import Path

from fakes import FakeBridge
from test_gazette import FakeGazetteWriter, _check, _keeper
from test_handle_informant_report import _report

from machiavillager.application.gazette_prompt import gives_away
from machiavillager.application.handle_informant_report import HandleInformantReport
from machiavillager.application.ports import GazetteDraft
from machiavillager.infrastructure.world_memory import OVERHEARD_KEPT, WorldDatabase

SECRET = "I am not paying that tax."
RETOLD = "Some would rather not pay what they owe the Empire."


def _overheard_on_day_four(tmp_path: Path) -> WorldDatabase:
    db = WorldDatabase(tmp_path / "gazette.sqlite")
    db.note_day(4)
    asyncio.run(HandleInformantReport(db)(_report([SECRET])))
    return db


def _edition(tmp_path: Path, source: str) -> tuple[FakeGazetteWriter, dict[str, str]]:
    writer = FakeGazetteWriter(draft=GazetteDraft("Bread is up.", "A new wall.", "", source))
    bridge = FakeBridge()

    _check(_keeper(_overheard_on_day_four(tmp_path), writer, bridge))

    return writer, {section.kind: section.text for section in bridge.actions[0].args.sections}


def test_a_day_with_only_overheard_talk_gets_an_anonymous_source(tmp_path: Path):
    _, sections = _edition(tmp_path, RETOLD)

    assert sections["source"] == RETOLD


def test_the_model_gets_the_words_and_not_the_name(tmp_path: Path):
    writer, _ = _edition(tmp_path, RETOLD)

    data = writer.calls[0][-1].content
    assert "I am not paying that tax." in data
    assert "Luciano" not in data


def test_a_source_that_names_the_player_is_left_out(tmp_path: Path):
    _, sections = _edition(tmp_path, "A source says luciano hates taxes.")

    assert "source" not in sections
    assert "front" in sections


def test_a_source_that_repeats_the_words_is_left_out(tmp_path: Path):
    _, sections = _edition(tmp_path, "Heard: i am not  paying that TAX!")

    assert "source" not in sections


def test_with_nothing_overheard_there_is_no_source(tmp_path: Path):
    db = WorldDatabase(tmp_path / "gazette.sqlite")
    db.append_chronicle(4, "event on day 4")
    writer = FakeGazetteWriter(draft=GazetteDraft("Bread is up.", "", "", "Invented gossip."))
    bridge = FakeBridge()

    _check(_keeper(db, writer, bridge))

    assert [section.kind for section in bridge.actions[0].args.sections] == ["front"]


def test_a_short_name_inside_another_word_gives_nothing_away():
    assert not gives_away("Bananas are plentiful.", [("Ana", "hm")])


def test_only_the_newest_lines_of_the_day_are_used_and_a_wipe_clears_them(tmp_path: Path):
    db = WorldDatabase(tmp_path / "gazette.sqlite")
    for number in range(OVERHEARD_KEPT + 2):
        db.overhear(4, "Luciano", f"line {number}")

    assert len(db.overheard(4)) == OVERHEARD_KEPT
    assert db.overheard(4)[-1] == ("Luciano", f"line {OVERHEARD_KEPT + 1}")
    db.wipe()
    assert db.overheard(4) == []
