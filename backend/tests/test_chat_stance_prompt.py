from machiavillager.application.prompt_builder import build_prompt
from machiavillager.application.prompt_parts import CHAT_BRAND_RULE
from machiavillager.domain.protocol import NpcSnapshot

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


def _state_text(stance, npc=None, scheme=None) -> str:
    messages = build_prompt(PERSONA, "Luciano", [], npc, stance=stance, scheme=scheme)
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
    assert CHAT_BRAND_RULE in _state_text("ally", _npc(), scheme="legion")
    assert CHAT_BRAND_RULE not in _state_text("dissident", _npc(), scheme="legion")
    assert CHAT_BRAND_RULE not in _state_text("ally", _npc())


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
