import copy
import json

import pytest
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.domain.protocol import DeliverBlackBookAction, parse_message

BLACK_BOOK_EXAMPLES = (
    "action_deliver_black_book.json",
    "action_deliver_black_book_empty.json",
)


def _example(name: str) -> dict:
    return json.loads((VALID_DIR / name).read_text(encoding="utf-8"))


def _entry(name: str = "Luciano", text: str = "Gave me a pie.") -> dict:
    return {"player_name": name, "text": text}


@pytest.mark.parametrize("name", BLACK_BOOK_EXAMPLES)
def test_black_book_examples_parse_as_deliver_black_book_actions(name: str):
    # The parser picks the class from the action name, so these must not fall through to another.
    raw = (VALID_DIR / name).read_text(encoding="utf-8")

    assert isinstance(parse_message(raw), DeliverBlackBookAction)


def test_an_empty_book_is_accepted():
    message = _example("action_deliver_black_book_empty.json")

    assert parse_message(json.dumps(message)).args.entries == []


def test_sixteen_entries_are_the_most_the_book_holds():
    message = _example("action_deliver_black_book.json")
    message["args"]["entries"] = [_entry(f"Player{index}") for index in range(16)]

    assert len(parse_message(json.dumps(message)).args.entries) == 16


def test_seventeen_entries_are_rejected():
    message = _example("action_deliver_black_book.json")
    message["args"]["entries"] = [_entry(f"Player{index}") for index in range(17)]

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_an_entry_of_256_characters_is_accepted():
    message = _example("action_deliver_black_book.json")
    message["args"]["entries"] = [_entry(text="x" * 900)]

    assert parse_message(json.dumps(message)).args.entries[0].text == "x" * 900


def test_an_entry_of_257_characters_is_rejected():
    message = _example("action_deliver_black_book.json")
    message["args"]["entries"] = [_entry(text="x" * 901)]

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_an_empty_entry_text_is_rejected():
    message = _example("action_deliver_black_book.json")
    message["args"]["entries"] = [_entry(text="")]

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


@pytest.mark.parametrize("player_name", ["", "x" * 17, "bad name"])
def test_a_player_name_outside_the_minecraft_rules_is_rejected(player_name: str):
    message = copy.deepcopy(_example("action_deliver_black_book.json"))
    message["args"]["entries"] = [_entry(name=player_name)]

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))
