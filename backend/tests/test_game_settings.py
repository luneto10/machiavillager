import asyncio
import json

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.game_settings import GameSettings, language_name
from machiavillager.application.handle_player_chat import HandlePlayerChat
from machiavillager.application.ports import Reply
from machiavillager.application.prompt_builder import build_prompt
from machiavillager.domain.protocol import PROTOCOL_VERSION, Succeeded, parse_message

PERSONA = "Persona."
PLAYER_EVENT = {
    "v": 1,
    "type": "event",
    "event_id": "evt_01HZX8K2M9",
    "event": "player_chat",
    "occurred_at": "2026-10-18T12:00:00Z",
    "data": {
        "player_uuid": "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69",
        "player_name": "Luciano",
        "text": "hi",
        "addressed": "name",
    },
}


class RecordingWriter:
    def __init__(self) -> None:
        self.calls: list = []

    async def write_reply(self, messages, **_):
        self.calls.append(messages)
        return Reply(lines=["Hi."])


class AcceptingBridge:
    async def request(self, action):
        return Succeeded(
            v=PROTOCOL_VERSION,
            type="action_status",
            request_id=action.request_id,
            status="succeeded",
        )


def _system(messages) -> str:
    return "\n".join(message.content for message in messages if message.role == "system")


def test_portuguese_tags_are_named_brazilian_portuguese():
    assert language_name("pt-BR") == "Brazilian Portuguese"
    assert language_name("pt") == "Brazilian Portuguese"


def test_english_tags_are_named_english():
    assert language_name("en") == "English"
    assert language_name("en-US") == "English"


def test_another_tag_is_passed_through_as_it_is():
    assert language_name("de") == "de"


def test_settings_start_at_the_server_defaults():
    settings = GameSettings("en", "mild")

    assert (settings.language(), settings.profanity()) == ("en", "mild")


def test_apply_sets_both_settings():
    settings = GameSettings("en", "mild")

    settings.apply("pt-BR", "full")

    assert (settings.language(), settings.profanity()) == ("pt-BR", "full")


def test_none_puts_each_setting_back_to_its_default():
    settings = GameSettings("en", "mild")
    settings.apply("pt-BR", "full")

    settings.apply(None, None)

    assert (settings.language(), settings.profanity()) == ("en", "mild")


def test_the_chat_prompt_names_the_chosen_language_and_drops_the_old_rule():
    text = _system(build_prompt(PERSONA, "Luciano", [], None, language="pt-BR"))

    assert "Always answer in Brazilian Portuguese, whatever language the player uses." in text
    assert "language of the player's last line" not in text


def test_chat_reads_the_language_at_each_reply():
    settings = GameSettings("en", "mild")
    writer = RecordingWriter()
    handler = HandlePlayerChat(
        writer,
        AcceptingBridge(),
        ConversationStore(),
        lambda: PERSONA,
        settings.profanity,
        lambda: "act_test00000001",
        lambda: 1000.0,
        language=settings.language,
    )

    asyncio.run(handler(parse_message(json.dumps(PLAYER_EVENT))))
    settings.apply("pt-BR", None)
    later = PLAYER_EVENT | {"event_id": "evt_01HZX8K2M8"}
    asyncio.run(handler(parse_message(json.dumps(later))))

    assert "Always answer in English" in _system(writer.calls[0])
    assert "Always answer in Brazilian Portuguese" in _system(writer.calls[1])


def test_chat_reads_the_profanity_at_each_reply():
    settings = GameSettings("en", "mild")
    writer = RecordingWriter()
    handler = HandlePlayerChat(
        writer,
        AcceptingBridge(),
        ConversationStore(),
        lambda: PERSONA,
        settings.profanity,
        lambda: "act_test00000001",
        lambda: 1000.0,
    )

    settings.apply(None, "full")
    asyncio.run(handler(parse_message(json.dumps(PLAYER_EVENT))))

    assert "Curse freely" in _system(writer.calls[0])
