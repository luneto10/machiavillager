import copy
import json

import pytest
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.domain.protocol import DeliverDiaryAction, parse_message


def _example(name: str) -> dict:
    return json.loads((VALID_DIR / name).read_text(encoding="utf-8"))


def _entry(text: str = "Day four. Bread.", day: int = 4) -> dict:
    return {"day": day, "text": text}


def test_the_diary_examples_parse_as_deliver_diary_actions():
    for name in ("action_deliver_diary.json", "action_deliver_diary_empty.json"):
        raw = (VALID_DIR / name).read_text(encoding="utf-8")

        assert isinstance(parse_message(raw), DeliverDiaryAction)


def test_an_empty_diary_is_accepted():
    message = _example("action_deliver_diary_empty.json")

    assert parse_message(json.dumps(message)).args.entries == []


def test_an_entry_of_600_characters_is_accepted():
    message = _example("action_deliver_diary.json")
    message["args"]["entries"] = [_entry(text="x" * 600)]

    assert parse_message(json.dumps(message)).args.entries[0].text == "x" * 600


def test_an_entry_of_601_characters_is_rejected():
    message = _example("action_deliver_diary.json")
    message["args"]["entries"] = [_entry(text="x" * 601)]

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_an_empty_entry_text_is_rejected():
    message = _example("action_deliver_diary.json")
    message["args"]["entries"] = [_entry(text="")]

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_sixty_entries_are_the_most_the_diary_holds():
    message = _example("action_deliver_diary.json")
    message["args"]["entries"] = [_entry(day=day) for day in range(60)]

    assert len(parse_message(json.dumps(message)).args.entries) == 60


def test_sixty_one_entries_are_rejected():
    message = _example("action_deliver_diary.json")
    message["args"]["entries"] = [_entry(day=day) for day in range(61)]

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_a_negative_day_is_rejected():
    message = copy.deepcopy(_example("action_deliver_diary.json"))
    message["args"]["entries"] = [_entry(day=-1)]

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_an_unknown_field_in_an_entry_is_rejected():
    message = copy.deepcopy(_example("action_deliver_diary.json"))
    message["args"]["entries"] = [{**_entry(), "player_name": "Luciano"}]

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))
