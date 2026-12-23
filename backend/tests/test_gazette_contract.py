import json

import pytest
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.domain.protocol import DeliverGazetteAction, parse_message


def _example() -> dict:
    return json.loads((VALID_DIR / "action_deliver_gazette.json").read_text(encoding="utf-8"))


def _rejected(args: dict) -> None:
    message = _example()
    message["args"].update(args)

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_the_example_parses_as_a_deliver_gazette_action():
    assert isinstance(parse_message(json.dumps(_example())), DeliverGazetteAction)


def test_an_edition_with_no_sections_is_rejected():
    _rejected({"sections": []})


def test_five_sections_are_rejected():
    _rejected({"sections": [{"kind": "front", "text": "Bread."}] * 5})


def test_a_section_over_450_characters_is_rejected():
    _rejected({"sections": [{"kind": "front", "text": "x" * 451}]})


def test_an_unknown_section_kind_is_rejected():
    _rejected({"sections": [{"kind": "sports", "text": "Bread."}]})


def test_an_unknown_field_is_rejected():
    _rejected({"sections": [{"kind": "front", "text": "Bread.", "author": "Steve"}]})
