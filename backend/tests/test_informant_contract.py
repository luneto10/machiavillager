import json

import pytest
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.domain.protocol import InformantReportEvent, parse_message


def _example() -> dict:
    return json.loads((VALID_DIR / "event_informant_report.json").read_text(encoding="utf-8"))


def _rejected(data: dict) -> None:
    message = _example()
    message["data"].update(data)

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_the_example_parses_as_an_informant_report():
    assert isinstance(parse_message(json.dumps(_example())), InformantReportEvent)


def test_a_report_with_nothing_heard_is_rejected():
    _rejected({"lines": []})


def test_nine_lines_are_rejected():
    _rejected({"lines": ["Bread."] * 9})


def test_a_line_over_256_characters_is_rejected():
    _rejected({"lines": ["x" * 257]})


def test_an_unknown_field_is_rejected():
    _rejected({"private": True})
