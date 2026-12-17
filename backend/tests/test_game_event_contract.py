import json

import pytest
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.domain.protocol import GameEventEvent, parse_message

GAME_EVENT_EXAMPLES = (
    "game_event_hit.json",
    "game_event_player_died.json",
    "game_event_killed_him.json",
    "game_event_gave_gift.json",
)


def _example(name: str) -> dict:
    return json.loads((VALID_DIR / name).read_text(encoding="utf-8"))


@pytest.mark.parametrize("name", GAME_EVENT_EXAMPLES)
def test_game_event_examples_parse_as_game_event_events(name: str):
    raw = (VALID_DIR / name).read_text(encoding="utf-8")

    assert isinstance(parse_message(raw), GameEventEvent)


@pytest.mark.parametrize("kind", ["teleport", "Hit", ""])
def test_an_unknown_kind_is_rejected(kind: str):
    message = _example("game_event_hit.json")
    message["data"]["kind"] = kind

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_free_text_from_the_mod_is_rejected():
    # The backend writes the sentence, so the mod cannot send any text of its own.
    message = _example("game_event_hit.json")
    message["data"]["text"] = "Luciano hit you."

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))
