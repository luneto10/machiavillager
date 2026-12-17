import pytest
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.domain.protocol import (
    DeliverLinesAction,
    DeliverLinesArgs,
    LinesNeededData,
    LinesNeededEvent,
    parse_message,
)

LINES_EXAMPLES = (
    ("event_lines_needed.json", LinesNeededEvent),
    ("action_deliver_lines.json", DeliverLinesAction),
    ("event_lines_needed_banded.json", LinesNeededEvent),
    ("action_deliver_lines_banded.json", DeliverLinesAction),
    ("event_lines_needed_mutter_situation.json", LinesNeededEvent),
    ("action_deliver_lines_mutter_situation.json", DeliverLinesAction),
)


def _args(lines: list[str]) -> dict:
    # A valid key, so each test changes only the lines it is about.
    return {"kind": "hint", "phase": "seeds", "mood": "bored", "lines": lines}


@pytest.mark.parametrize(("name", "model"), LINES_EXAMPLES)
def test_lines_examples_parse_as_their_message(name: str, model: type):
    # The parser picks the class from the event or action name, so each must land on its own model.
    raw = (VALID_DIR / name).read_text(encoding="utf-8")

    assert isinstance(parse_message(raw), model)


def test_placeholder_other_than_player_x_z_is_rejected():
    # Any other brace would be spoken as is, so the batch is refused before the mod sees it.
    with pytest.raises(ValidationError):
        DeliverLinesArgs(**_args(["Hi {name}."]))


def test_placeholders_player_x_z_are_accepted():
    args = DeliverLinesArgs(**_args(["{player}, {x} {z}."]))

    assert args.lines == ["{player}, {x} {z}."]


def test_empty_lines_list_is_rejected():
    with pytest.raises(ValidationError):
        DeliverLinesArgs(**_args([]))


def test_thirty_one_lines_are_rejected():
    with pytest.raises(ValidationError):
        DeliverLinesArgs(**_args(["Hi."] * 31))


def test_line_of_161_characters_is_rejected():
    with pytest.raises(ValidationError):
        DeliverLinesArgs(**_args(["x" * 161]))


def test_unknown_kind_is_rejected():
    with pytest.raises(ValidationError):
        DeliverLinesArgs(**{**_args(["Hi."]), "kind": "shout"})


def test_lines_needed_with_a_bad_phase_is_rejected():
    with pytest.raises(ValidationError):
        LinesNeededData(kind="hint", phase="nope", mood="calm")


@pytest.mark.parametrize(
    "kind",
    [
        "hurt",
        "teleport",
        "meeting_opening",
        "meeting_status",
        "meeting_village",
        "meeting_bond",
        "meeting_independence",
        "meeting_closing",
        "meeting_rude",
    ],
)
def test_new_line_kinds_are_accepted_by_the_contract(kind):
    assert DeliverLinesArgs(**{**_args(["Hi."]), "kind": kind}).kind == kind


@pytest.mark.parametrize("band", ["despised", "distrusted", "neutral", "liked", "adored"])
def test_every_band_is_accepted_on_both_messages(band):
    assert LinesNeededData(kind="hurt", phase="seeds", mood="calm", band=band).band == band
    assert DeliverLinesArgs(**{**_args(["Hi."]), "band": band}).band == band


def test_unknown_band_is_rejected_on_both_messages():
    with pytest.raises(ValidationError):
        LinesNeededData(kind="hurt", phase="seeds", mood="calm", band="hated")
    with pytest.raises(ValidationError):
        DeliverLinesArgs(**{**_args(["Hi."]), "band": "hated"})


@pytest.mark.parametrize("situation", ["night", "rain", "despised_near"])
def test_every_situation_is_accepted_on_both_messages_for_mutter(situation):
    event = LinesNeededData(kind="mutter", phase="seeds", mood="calm", situation=situation)
    action = DeliverLinesArgs(**{**_args(["Hi."]), "kind": "mutter", "situation": situation})

    assert event.situation == situation
    assert action.situation == situation


def test_unknown_situation_is_rejected_on_both_messages():
    with pytest.raises(ValidationError):
        LinesNeededData(kind="mutter", phase="seeds", mood="calm", situation="fog")
    with pytest.raises(ValidationError):
        DeliverLinesArgs(**{**_args(["Hi."]), "kind": "mutter", "situation": "fog"})


@pytest.mark.parametrize("kind", ["bark", "hint", "hurt", "meeting_status"])
def test_a_situation_on_any_other_kind_is_rejected_on_both_messages(kind):
    with pytest.raises(ValidationError):
        LinesNeededData(kind=kind, phase="seeds", mood="calm", situation="rain")
    with pytest.raises(ValidationError):
        DeliverLinesArgs(**{**_args(["Hi."]), "kind": kind, "situation": "rain"})


def test_a_situation_never_comes_with_a_band():
    with pytest.raises(ValidationError):
        LinesNeededData(
            kind="mutter", phase="seeds", mood="calm", band="despised", situation="rain"
        )
    with pytest.raises(ValidationError):
        DeliverLinesArgs(
            **{**_args(["Hi."]), "kind": "mutter", "band": "despised", "situation": "rain"}
        )


def test_a_mutter_without_a_situation_is_accepted():
    assert LinesNeededData(kind="mutter", phase="seeds", mood="calm").situation is None


def test_band_may_be_left_out_but_not_sent_as_null():
    assert LinesNeededData(kind="bark", phase="seeds", mood="calm").band is None
    with pytest.raises(ValidationError):
        LinesNeededData(kind="bark", phase="seeds", mood="calm", band=None)
