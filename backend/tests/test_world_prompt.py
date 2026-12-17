from machiavillager.application.prompt_builder import build_prompt
from machiavillager.domain.protocol import NpcSnapshot

PERSONA = "## Shared\nYou are a townsman.\n"
HEADER = "What you can see right now (real; say only these, do not invent more):"
UNKNOWN = (
    "He asked about the world and you could not check it: say you do not know; "
    "never invent places, recipes or numbers."
)


def _npc() -> NpcSnapshot:
    return NpcSnapshot(
        phase="seeds",
        mood="calm",
        affinity=50,
        independence=63,
        nearby_players=["Luciano"],
        dimension="minecraft:overworld",
        x=120,
        y=64,
        z=-340,
        if_asked_to_come="refuses",
    )


def _state(**world) -> str:
    messages = build_prompt(PERSONA, "Luciano", [], _npc(), **world)
    return messages[3].content


def test_the_facts_are_listed_under_the_header_one_per_line():
    text = _state(facts=["nearest village at x=-1569 z=-334", "3 diamonds in view"])

    assert f"{HEADER}\n- nearest village at x=-1569 z=-334\n- 3 diamonds in view" in text


def test_the_unknown_world_rule_is_given_when_he_asked_and_nothing_came_back():
    text = _state(facts=None, asked_world=True)

    assert UNKNOWN in text
    assert HEADER not in text


def test_facts_take_precedence_over_the_unknown_world_rule():
    text = _state(facts=["a fact"], asked_world=True)

    assert HEADER in text
    assert UNKNOWN not in text


def test_ordinary_chat_adds_no_world_text_and_the_prompt_is_unchanged():
    plain = build_prompt(PERSONA, "Luciano", [], _npc())
    explicit = build_prompt(PERSONA, "Luciano", [], _npc(), facts=[], asked_world=False)

    assert plain == explicit
    assert HEADER not in plain[3].content
    assert UNKNOWN not in plain[3].content


def test_the_world_lines_sit_after_the_plan_and_before_independence():
    text = _state(facts=["a fact"], stance="ally")

    assert text.index("Toward his plan") < text.index(HEADER) < text.index("Independence:")
