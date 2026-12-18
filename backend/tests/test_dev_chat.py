import time
from dataclasses import replace
from typing import Any
from uuid import UUID

from fakes import connect_fake_mod, make_client, status_json
from fastapi.testclient import TestClient

from machiavillager.api.bridge.ids import new_request_id
from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.handle_player_chat import HandlePlayerChat
from machiavillager.application.ports import GameActions, MemoryTools, Reply, WorldLook
from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.protocol import (
    MAX_LINE_LENGTH,
    SpeakAction,
    parse_message,
)

ECHO_PREFIX = "(echo) "
PLAYER_UUID = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"
CONVERSATION_ID = "conv_01HZX8K2M9"


def _chat(client: TestClient, **fields: Any) -> Any:
    return client.post("/dev/chat", json={"player_name": "Luciano", "text": "hi"} | fields)


def test_chat_endpoint_is_absent_when_dev_endpoints_are_off():
    response = _chat(make_client(dev_endpoints=False, dev_echo=False))

    assert response.status_code == 404


def test_unknown_address_is_rejected_before_reaching_the_handler():
    with make_client(dev_endpoints=True, dev_echo=False) as client:
        response = _chat(client, addressed="shout")

    assert response.status_code == 422


def test_a_player_name_the_contract_refuses_is_rejected_not_a_server_error():
    with make_client(dev_endpoints=True, dev_echo=False) as client:
        response = _chat(client, player_name="bad name!")

    # The shared name pattern runs at the route, so it never reaches the domain to raise a 500.
    assert response.status_code == 422


def test_chat_is_accepted_when_echo_is_off():
    with make_client(dev_endpoints=True, dev_echo=False) as client:
        response = _chat(client)

    assert response.status_code == 202
    assert response.json()["event_id"].startswith("evt_")


def test_echo_repeats_a_public_chat_line_to_the_mod():
    with (
        make_client(dev_endpoints=True, dev_echo=True) as client,
        connect_fake_mod(client) as mod,
    ):
        response = _chat(client, text="hi there")
        action = parse_message(mod.receive_text())
        mod.send_text(status_json(action.request_id, "succeeded"))

    assert response.status_code == 202
    assert isinstance(action, SpeakAction)
    assert action.args.lines == [ECHO_PREFIX + "hi there"]
    # Public chat is spoken normally, so there is no private recipient.
    assert action.args.to is None
    # The echo answers the chat event, so the mod treats it as a reply, not unprompted speech.
    assert action.in_reply_to == response.json()["event_id"]


def test_echo_answers_a_private_chat_privately():
    with (
        make_client(dev_endpoints=True, dev_echo=True) as client,
        connect_fake_mod(client) as mod,
    ):
        _chat(client, text="psst", addressed="private", player_uuid=PLAYER_UUID)
        action = parse_message(mod.receive_text())
        assert isinstance(action, SpeakAction)
        mod.send_text(status_json(action.request_id, "succeeded"))

    assert action.args.lines[0].startswith(ECHO_PREFIX)
    assert action.args.to == UUID(PLAYER_UUID)


def test_echo_keeps_the_conversation_id_of_the_chat():
    with (
        make_client(dev_endpoints=True, dev_echo=True) as client,
        connect_fake_mod(client) as mod,
    ):
        _chat(client, addressed="conversation", conversation_id=CONVERSATION_ID)
        action = parse_message(mod.receive_text())
        assert isinstance(action, SpeakAction)
        mod.send_text(status_json(action.request_id, "succeeded"))

    assert action.conversation_id == CONVERSATION_ID


def test_echo_truncates_a_long_line_to_the_protocol_limit():
    with (
        make_client(dev_endpoints=True, dev_echo=True) as client,
        connect_fake_mod(client) as mod,
    ):
        _chat(client, text="x" * MAX_LINE_LENGTH)
        action = parse_message(mod.receive_text())
        assert isinstance(action, SpeakAction)
        mod.send_text(status_json(action.request_id, "succeeded"))

    assert len(action.args.lines[0]) == MAX_LINE_LENGTH
    assert action.args.lines[0].startswith(ECHO_PREFIX)


class _FixedWriter:
    """Stands in for the LLM: answers with fixed lines, so no network is used."""

    async def write_reply(
        self,
        messages: list[PromptMessage],
        *,
        irritated: bool,
        look: WorldLook | None = None,
        actions: GameActions | None = None,
        memory: MemoryTools | None = None,
    ) -> Reply:
        return Reply(lines=["Ah, Luciano.", "Sit down."])


def test_player_chat_gets_the_ai_reply_over_the_real_bridge():
    with (
        make_client(dev_endpoints=True, dev_echo=False) as client,
        connect_fake_mod(client) as mod,
    ):
        # The app's real bridge, a fake writer: the reply path runs end to end without a model.
        services = client.app.state.services
        client.app.state.services = replace(
            services,
            handle_player_chat=HandlePlayerChat(
                _FixedWriter(),
                services.game_bridge,
                ConversationStore(),
                lambda: "Persona.",
                lambda: "mild",
                new_request_id,
                time.monotonic,
            ),
        )
        response = _chat(client, text="hi there", addressed="private", player_uuid=PLAYER_UUID)
        action = parse_message(mod.receive_text())
        assert isinstance(action, SpeakAction)
        mod.send_text(status_json(action.request_id, "succeeded"))

    assert response.status_code == 202
    assert action.args.lines == ["Ah, Luciano.", "Sit down."]
    assert action.in_reply_to == response.json()["event_id"]
    assert action.args.to == UUID(PLAYER_UUID)
