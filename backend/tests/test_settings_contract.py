import asyncio
import json

import pytest
from fakes import make_services
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.api.bridge.events import handle_event
from machiavillager.domain.protocol import Hello, SettingsChangedEvent, parse_message

HELLO = {"v": 1, "type": "hello", "mod_version": "0.1.0", "protocol": 1}


def _example(name: str) -> dict:
    return json.loads((VALID_DIR / name).read_text(encoding="utf-8"))


def _hello(**fields: object) -> str:
    return json.dumps(HELLO | fields)


def test_hello_without_a_language_or_profanity_has_none():
    message = parse_message(json.dumps(HELLO))

    assert isinstance(message, Hello)
    assert (message.language, message.profanity) == (None, None)


def test_hello_keeps_its_language_and_profanity():
    message = parse_message(_hello(language="pt-BR", profanity="full"))

    assert (message.language, message.profanity) == ("pt-BR", "full")


@pytest.mark.parametrize("language", ["", "e", "english-language-long", "en_US", "123", None])
def test_a_bad_hello_language_is_rejected(language):
    with pytest.raises(ValidationError):
        parse_message(_hello(language=language))


@pytest.mark.parametrize("profanity", ["Full", "none", "", None])
def test_a_bad_hello_profanity_is_rejected(profanity):
    with pytest.raises(ValidationError):
        parse_message(_hello(profanity=profanity))


def test_the_settings_changed_example_parses_as_settings_changed():
    message = parse_message(json.dumps(_example("event_settings_changed.json")))

    assert isinstance(message, SettingsChangedEvent)
    assert (message.data.language, message.data.profanity) == ("en", "mild")


@pytest.mark.parametrize("missing", ["language", "profanity"])
def test_settings_changed_needs_both_fields(missing):
    message = _example("event_settings_changed.json")
    del message["data"][missing]

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_settings_changed_rejects_an_unknown_profanity_level():
    message = _example("event_settings_changed.json")
    message["data"]["profanity"] = "brutal"

    with pytest.raises(ValidationError):
        parse_message(json.dumps(message))


def test_settings_changed_sets_the_language_and_profanity():
    services = make_services()
    event = parse_message(json.dumps(_example("event_settings_changed.json")))

    asyncio.run(handle_event(event, services))

    settings = services.game_settings
    assert (settings.language(), settings.profanity()) == ("en", "mild")
