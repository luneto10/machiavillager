from machiavillager.application.prompt_builder import build_prompt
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


def _state_text(stance, npc=None) -> str:
    messages = build_prompt(PERSONA, "Luciano", [], npc, stance=stance)
    return messages[3].content


def test_stance_words_are_in_the_state_when_the_mod_sent_it():
    assert "Toward his plan: refused him" in _state_text("dissident", _npc())
    assert "Toward his plan: is with him" in _state_text("ally", _npc())


def test_no_plan_line_without_a_stance():
    assert "Toward his plan" not in _state_text(None, _npc())


def test_stance_is_kept_when_the_game_state_is_unknown():
    text = _state_text("undecided", None)

    assert "Toward his plan: has not decided" in text
    assert "Game state unknown" in text
