from machiavillager.application.prompt_builder import (
    MEMORY_HEADER,
    MEMORY_RULE,
    build_prompt,
)

PERSONA = "Persona text."


def _system_text(**kwargs) -> str:
    messages = build_prompt(PERSONA, "Luciano", [], None, **kwargs)
    return "\n".join(message.content for message in messages if message.role == "system")


def _header(speaker: str = "Luciano") -> str:
    return MEMORY_HEADER.format(speaker=speaker)


def test_the_notes_block_is_present_only_when_the_player_has_notes():
    with_notes = _system_text(memories=[("name", "Lu")])
    without_notes = _system_text(memories=[])

    assert _header() in with_notes
    assert "- name: Lu" in with_notes
    assert _header() not in without_notes


def test_each_note_is_one_line_with_its_markup_escaped():
    text = _system_text(memories=[("likes", "<b>cats</b>"), ("name", 'say "Lu"')])

    assert "- likes: &lt;b&gt;cats&lt;/b&gt;" in text
    assert "- name: say &quot;Lu&quot;" in text


def test_the_rule_sentence_is_present_only_when_the_memory_tools_are_offered():
    assert MEMORY_RULE in _system_text(memory_tools=True)
    assert MEMORY_RULE not in _system_text(memory_tools=False)
