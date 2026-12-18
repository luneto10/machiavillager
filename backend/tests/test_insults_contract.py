"""Contract rules for insults_opt_out, the flag the mod sends with his state on player_chat."""

import pytest
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.application.prompt_builder import build_prompt
from machiavillager.domain.protocol import NpcSnapshot, PlayerChatEvent, parse_message

OPT_OUT_SENTENCE = "They opted out of insults: never insult them, whatever you feel."


def _state_text(npc: NpcSnapshot) -> str:
    messages = build_prompt("", "Luciano", [], npc)
    return messages[3].content


def _npc(**fields) -> dict:
    # A valid state with the flag left out, so each test changes only the field it is about.
    base = {
        "phase": "seeds",
        "mood": "bored",
        "affinity": 37,
        "independence": 63,
        "nearby_players": ["Luciano"],
        "dimension": "minecraft:overworld",
        "x": 120,
        "y": 64,
        "z": -340,
        "if_asked_to_come": "refuses",
    }
    return {**base, **fields}


def test_insults_opt_out_defaults_to_false_when_absent():
    assert NpcSnapshot(**_npc()).insults_opt_out is False


def test_insults_opt_out_true_is_accepted():
    assert NpcSnapshot(**_npc(insults_opt_out=True)).insults_opt_out is True


def test_insults_opt_out_must_be_a_boolean_not_a_string():
    with pytest.raises(ValidationError):
        NpcSnapshot(**_npc(insults_opt_out="true"))


def test_insults_opt_out_explicit_null_is_rejected():
    with pytest.raises(ValidationError):
        NpcSnapshot(**_npc(insults_opt_out=None))


def test_insults_opt_out_example_parses_as_player_chat():
    raw = (VALID_DIR / "event_player_chat_insults_opt_out.json").read_text(encoding="utf-8")
    event = parse_message(raw)

    assert isinstance(event, PlayerChatEvent)
    assert event.data.npc.insults_opt_out is True


def test_opt_out_adds_the_sentence_to_the_speakers_state_block():
    assert OPT_OUT_SENTENCE in _state_text(NpcSnapshot(**_npc(insults_opt_out=True)))


def test_no_opt_out_leaves_the_sentence_out_of_the_state_block():
    assert OPT_OUT_SENTENCE not in _state_text(NpcSnapshot(**_npc()))
