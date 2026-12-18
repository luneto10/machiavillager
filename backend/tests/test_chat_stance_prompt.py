import json

import pytest
from pydantic import ValidationError

from machiavillager.application.prompt_builder import build_prompt
from machiavillager.application.prompt_parts import CHAT_BRAND_HOLD, brand_rule
from machiavillager.domain.protocol import NpcSnapshot, parse_message

PERSONA = "## Shared\nYou are a townsman.\n"


def _npc() -> NpcSnapshot:
    return NpcSnapshot(
        phase="seeds",
        mood="calm",
        affinity=37,
        independence=63,
        nearby_players=["Luciano"],
        dimension="minecraft:overworld",
        x=120,
        y=64,
        z=-340,
        if_asked_to_come="refuses",
    )


def _state_text(stance, npc=None, scheme=None, stance_minutes_ago=None) -> str:
    messages = build_prompt(
        PERSONA,
        "Luciano",
        [],
        npc,
        stance=stance,
        scheme=scheme,
        stance_minutes_ago=stance_minutes_ago,
    )
    return messages[3].content


PLAN_LINE = (
    "His plan: the Emerald Empire, built as an empire held by an army: "
    "he wants generals and soldiers under his command."
)


def _npc_with_affinity(affinity: int) -> NpcSnapshot:
    return NpcSnapshot(
        phase="seeds",
        mood="calm",
        affinity=affinity,
        independence=63,
        nearby_players=["Luciano"],
        dimension="minecraft:overworld",
        x=120,
        y=64,
        z=-340,
        if_asked_to_come="refuses",
    )


def test_stance_words_are_in_the_state_when_the_mod_sent_it():
    assert "Toward his plan: this player turned down his proposal" in _state_text(
        "dissident", _npc()
    )
    assert "Toward his plan: is with him" in _state_text("ally", _npc())


def test_the_chat_brand_rule_comes_with_the_plan_line_only():
    assert brand_rule("en") in _state_text("ally", _npc(), scheme="legion")
    assert CHAT_BRAND_HOLD in _state_text("ally", _npc(), scheme="legion")
    assert brand_rule("en") not in _state_text("dissident", _npc(), scheme="legion")
    assert CHAT_BRAND_HOLD not in _state_text("ally", _npc())


def test_no_plan_line_without_a_stance():
    assert "Toward his plan" not in _state_text(None, _npc())


def test_stance_is_kept_when_the_game_state_is_unknown():
    text = _state_text("undecided", None)

    assert "Toward his plan: has not decided" in text
    assert "Game state unknown" in text


# The plan line: chat gives it under the same visibility rule as the meeting, and the stance stays.


def test_plan_line_is_given_to_an_ally_whatever_the_affinity():
    text = _state_text("ally", _npc(), scheme="legion")

    assert PLAN_LINE in text
    assert "Toward his plan: is with him" in text


def test_plan_line_is_given_to_a_neutral_player():
    assert PLAN_LINE in _state_text("undecided", _npc_with_affinity(50), scheme="legion")


def test_plan_line_is_hidden_from_a_distrusted_player():
    # _npc() has affinity 37, a distrusted band, and no stance to raise it.
    assert "His plan:" not in _state_text("undecided", _npc(), scheme="legion")


def test_plan_line_is_hidden_from_a_dissident():
    assert "His plan:" not in _state_text("dissident", _npc(), scheme="legion")


def test_plan_line_is_absent_without_a_scheme_or_without_game_state():
    assert "His plan:" not in _state_text("ally", _npc())
    assert "His plan:" not in _state_text("ally", None, scheme="legion")


def test_plan_line_shows_how_long_ago_a_dissident_answered():
    text = _state_text("dissident", _npc(), stance_minutes_ago=12)

    assert "Toward his plan: this player turned down his proposal (answered 12 minutes ago)" in text


def test_plan_line_has_no_answer_time_when_the_mod_did_not_send_it():
    assert "answered" not in _state_text("dissident", _npc())


def test_plan_line_has_no_answer_time_for_an_undecided_player():
    text = _state_text("undecided", _npc(), stance_minutes_ago=12)

    assert "Toward his plan: has not decided" in text
    assert "answered" not in text


def test_player_chat_event_parses_the_minutes_since_the_answer():
    event = _chat_event(stance="dissident", stance_minutes_ago=12)

    assert event.data.stance_minutes_ago == 12


@pytest.mark.parametrize("minutes", [-1, None])
def test_player_chat_event_rejects_negative_or_explicit_null_minutes(minutes):
    with pytest.raises(ValidationError):
        _chat_event(stance="dissident", stance_minutes_ago=minutes)


def _chat_event(**data):
    message = {
        "v": 1,
        "type": "event",
        "event_id": "evt_01HZX8K2N8",
        "event": "player_chat",
        "occurred_at": "2026-10-18T12:11:00Z",
        "data": {
            "player_uuid": "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69",
            "player_name": "Luciano",
            "text": "hi",
            "addressed": "near",
            **data,
        },
    }
    return parse_message(json.dumps(message))
