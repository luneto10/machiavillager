import json

import pytest
from pydantic import ValidationError

from machiavillager.domain.protocol import Hello, parse_message

HELLO = {"v": 1, "type": "hello", "mod_version": "0.1.0", "protocol": 1}
LONGEST_WORLD = 100


def _hello(**fields: object) -> str:
    return json.dumps(HELLO | fields)


def test_hello_without_a_world_has_none():
    message = parse_message(json.dumps(HELLO))

    assert isinstance(message, Hello)
    assert message.world is None


def test_hello_keeps_its_world():
    assert parse_message(_hello(world="New World-1234567890")).world == "New World-1234567890"


def test_a_world_of_the_longest_allowed_length_is_accepted():
    assert parse_message(_hello(world="w" * LONGEST_WORLD)).world == "w" * LONGEST_WORLD


@pytest.mark.parametrize("world", ["", "w" * (LONGEST_WORLD + 1)])
def test_an_empty_or_too_long_world_is_rejected(world: str):
    with pytest.raises(ValidationError):
        parse_message(_hello(world=world))


def test_an_explicit_null_world_is_rejected():
    with pytest.raises(ValidationError):
        parse_message(_hello(world=None))
