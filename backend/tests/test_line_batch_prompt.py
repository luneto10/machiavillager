import pytest

from machiavillager.application.line_batch_prompt import (
    BATCH_USER_MESSAGE,
    MEETING_CLARITY,
    PLAIN_MUTTER_RULE,
    SITUATION_RULES,
    build_band_batch_prompt,
    build_batch_prompt,
)
from machiavillager.application.prompt_builder import PROFANITY_RULES
from machiavillager.application.prompt_parts import SECRECY_RULES, WORLD_RULE
from machiavillager.domain.npc_state import (
    AFFINITY_BANDS,
    BAND_NAMES,
    affinity_words,
    band_sample_value,
    register_words,
)

PERSONA = """\
Shared intro about him.

## Phase: partner
Partner section text.

## Phase: war
War section text.
"""


def _build(
    kind="hint",
    phase="partner",
    mood="bored",
    *,
    language="pt-BR",
    profanity="mild",
    count=15,
    band=None,
    situation=None,
):
    return build_batch_prompt(
        PERSONA,
        kind,
        phase,
        mood,
        language=language,
        profanity=profanity,
        count=count,
        band=band,
        situation=situation,
    )


def _system_text(messages) -> str:
    return "\n".join(message.content for message in messages if message.role == "system")


def _build_bands(kind="hint", mood="bored", *, count_per_band=8):
    return build_band_batch_prompt(
        PERSONA,
        kind,
        "partner",
        mood,
        language="pt-BR",
        profanity="mild",
        count_per_band=count_per_band,
    )


def test_band_batch_states_the_feeling_words_of_all_five_bands():
    text = _system_text(_build_bands(kind="hurt"))

    for band in BAND_NAMES:
        assert f"Bucket {band}. How he feels about this player: " in text
        assert affinity_words(band_sample_value(band)) in text


@pytest.mark.parametrize("kind", ["meeting_status", "meeting_independence"])
def test_band_batch_gives_each_bucket_its_own_secrecy_rule_for_a_plan_kind(kind):
    text = _system_text(_build_bands(kind=kind))

    for band in BAND_NAMES:
        assert SECRECY_RULES[band] in text


def test_band_batch_gives_no_secrecy_rule_for_a_kind_that_is_not_secret():
    assert "Secrecy:" not in _system_text(_build_bands(kind="hurt"))


def test_band_batch_asks_for_the_count_per_bucket_and_says_buckets_differ():
    text = _system_text(_build_bands(count_per_band=6))

    assert "Write exactly 6 different lines" in text
    assert "for EACH of the five buckets" in text
    assert "clearly differ in tone and warmth" in text
    assert "No line may repeat across buckets." in text


def test_band_batch_leaves_out_the_register_about_answering_insults():
    text = _system_text(_build_bands(kind="bark"))

    for band in AFFINITY_BANDS:
        assert band.register not in text
    assert "speaks first, on his own" in text
    assert "Poxa" in text


def test_band_batch_answers_with_the_band_tool_once():
    messages = _build_bands()

    assert messages[-1].content == BATCH_USER_MESSAGE
    assert "Answer by calling deliver_band_lines once" in _system_text(messages)


def test_the_request_is_the_fixed_user_message():
    messages = _build()

    assert messages[-1].role == "user"
    assert messages[-1].content == BATCH_USER_MESSAGE == "Write the lines."


def test_the_count_and_the_language_are_in_the_rules():
    text = _system_text(_build(count=12, language="pt-BR"))

    assert "Write 12 different lines" in text
    assert "language with tag pt-BR" in text


@pytest.mark.parametrize(
    ("mood", "rule"),
    [
        (
            "calm",
            "Mood calm: warm and playful. Tease like a friend; "
            "no insults and no cursing at the player.",
        ),
        (
            "bored",
            "Mood bored: sarcastic. Poke the player for a reaction, a mild dig, no heavy insults.",
        ),
        ("irritated", "Mood irritated: fuming. Roast the player by name, heavy insults allowed."),
    ],
)
def test_each_mood_gets_its_own_tone(mood, rule):
    assert rule in _system_text(_build(mood=mood))


@pytest.mark.parametrize("kind", ["bark", "hint", "mutter"])
def test_every_kind_asks_for_normal_punctuated_sentences(kind):
    text = _system_text(_build(kind=kind))

    assert (
        "Write normal sentences with capital letters and punctuation; the lines are read aloud."
    ) in text


@pytest.mark.parametrize("kind", ["bark", "hint", "mutter"])
def test_every_kind_forbids_em_and_en_dashes(kind):
    text = _system_text(_build(kind=kind))

    assert "Never use em dashes or en dashes; use commas or periods." in text


@pytest.mark.parametrize("kind", ["bark", "hint", "mutter"])
def test_every_kind_says_to_translate_the_example_not_copy_it(kind):
    text = _system_text(_build(kind=kind))

    assert ("Translate the idea into the target language; never copy the example.") in text


@pytest.mark.parametrize("kind", ["bark", "hint", "mutter"])
def test_the_mood_is_only_tone_and_comes_before_the_kind_rule(kind):
    text = _system_text(_build(kind=kind, mood="bored"))

    assert "The mood sets only the tone. The kind rule below always wins." in text
    assert text.index("Mood bored") < text.index("The mood sets only the tone")
    assert text.index("The mood sets only the tone") < text.index("Kind " + kind)


def test_hint_rules_require_coordinates_on_every_line_and_the_name_only_sometimes():
    text = _system_text(_build(kind="hint"))

    assert "did you see the village at {x}, {z}?" in text
    assert "Include {x} and {z} in EVERY line" in text
    assert "{player} in at most one line in three" in text
    assert "Between us, {player}: the village at {x}, {z} has too many emeralds" in text
    assert "A line without {x} and {z} is wrong." in text


def test_bark_rules_use_the_player_placeholder_sparingly():
    text = _system_text(_build(kind="bark"))

    assert "Kind bark" in text
    assert "Put {player} in at most one line in three" in text
    assert "never {x} or {z}" in text
    assert "e.g. 'Careful with that lava.' or 'Hey {player}, careful with that lava.'" in text


ADDRESS_RULE = (
    "Speak TO the player in the second person. Use {player} only as a call or address "
    "(for example at the start followed by a comma, or at the end), never as the subject "
    "of a sentence about them."
)


@pytest.mark.parametrize("kind", ["bark", "hint"])
def test_bark_and_hint_speak_to_the_player_and_use_player_only_as_an_address(kind):
    assert ADDRESS_RULE in _system_text(_build(kind=kind))


@pytest.mark.parametrize("situation", ["night", "rain", "despised_near"])
def test_a_mutter_gets_the_rule_of_its_own_situation_only(situation):
    text = _system_text(_build(kind="mutter", situation=situation))

    assert SITUATION_RULES[situation] in text
    for other in SITUATION_RULES.keys() - {situation}:
        assert SITUATION_RULES[other] not in text
    assert PLAIN_MUTTER_RULE not in text


def test_a_plain_mutter_forbids_the_weather_and_the_people_near_him():
    text = _system_text(_build(kind="mutter"))

    assert PLAIN_MUTTER_RULE in text
    for rule in SITUATION_RULES.values():
        assert rule not in text


@pytest.mark.parametrize("kind", ["bark", "hint", "hurt"])
def test_a_non_mutter_prompt_has_no_situation_or_weather_rule(kind):
    text = _system_text(_build(kind=kind, situation="rain"))

    assert PLAIN_MUTTER_RULE not in text
    for rule in SITUATION_RULES.values():
        assert rule not in text


def test_mutter_does_not_get_the_address_rule():
    assert ADDRESS_RULE not in _system_text(_build(kind="mutter"))


def test_hint_writes_the_coordinates_as_x_comma_z():
    assert "Write the coordinates as '{x}, {z}'." in _system_text(_build(kind="hint"))


def test_mutter_prompt_names_no_placeholder_and_forbids_braces():
    text = _system_text(_build(kind="mutter"))

    assert "Kind mutter" in text
    assert "Complain or scheme about the game" in text
    assert "Never address anyone in the second person" in text
    assert "Write no braces at all." in text
    assert "e.g. 'Gravel always falls on the one who digs.'" in text
    assert "{player}" not in text
    assert "{x}" not in text
    assert "{z}" not in text


@pytest.mark.parametrize(
    ("kind", "rule"),
    [
        ("bark", "The only brace allowed is {player}; write no other braces."),
        ("hint", "The only braces allowed are {player}, {x} and {z}; write no other braces."),
        ("mutter", "Write no braces at all."),
    ],
)
def test_each_kind_states_its_own_brace_rule(kind, rule):
    assert rule in _system_text(_build(kind=kind))


def test_profanity_rule_is_the_shared_text_for_the_level():
    messages = _build(profanity="full")

    assert PROFANITY_RULES["full"] in [message.content for message in messages]


def test_persona_keeps_only_the_phase_section():
    text = _system_text(_build(phase="partner"))

    assert "Shared intro about him." in text
    assert "Partner section text." in text
    assert "War section text." not in text


def test_batch_rules_come_before_the_persona_and_the_profanity():
    messages = _build()

    system = [message.content for message in messages if message.role == "system"]
    assert system[0].startswith("Write 15 different lines")
    assert system[1].startswith("Shared intro about him.")
    assert system[2] == PROFANITY_RULES["mild"]


@pytest.mark.parametrize("band", ["despised", "distrusted", "neutral", "liked", "adored"])
def test_banded_kind_states_the_feeling_words_of_its_band(band):
    value = {"despised": 10, "distrusted": 30, "neutral": 50, "liked": 70, "adored": 90}[band]
    text = _system_text(_build(kind="hurt", band=band))

    expected = f"How he feels about this player: {affinity_words(value)}. {register_words(value)}"
    assert expected in text


def test_despised_band_gets_the_rude_register_and_the_despise_words():
    text = _system_text(_build(kind="meeting_bond", band="despised"))

    assert "you despise them. Be openly rude to them" in text


def test_bark_prompt_has_no_feeling_line():
    assert "How he feels about this player" not in _system_text(_build(kind="bark"))


@pytest.mark.parametrize(
    ("kind", "rule"),
    [
        ("hurt", "The only brace allowed is {player}, at most once; write no other braces."),
        ("teleport", "Write no braces at all."),
        ("meeting_opening", "The only brace allowed is {player}; write no other braces."),
        (
            "meeting_village",
            "The only braces allowed are {player}, {x} and {z}; write no other braces.",
        ),
        ("meeting_closing", "Write no braces at all."),
        ("meeting_rude", "Write no braces at all."),
    ],
)
def test_new_kinds_state_their_own_brace_rule(kind, rule):
    assert rule in _system_text(_build(kind=kind))


def test_meeting_village_needs_both_coordinates_on_every_line():
    text = _system_text(_build(kind="meeting_village"))

    assert "Include {x} and {z} in EVERY line" in text
    assert "A line without {x} and {z} is wrong." in text


@pytest.mark.parametrize("kind", ["meeting_status", "meeting_independence"])
@pytest.mark.parametrize("band", ["despised", "distrusted", "neutral", "liked", "adored"])
def test_plan_kinds_carry_the_secrecy_rule_of_their_band(kind, band):
    text = _system_text(_build(kind=kind, band=band))

    assert SECRECY_RULES[band] in text
    assert "This secrecy rule wins over the kind rule above." in text


@pytest.mark.parametrize("band", ["despised", "distrusted"])
def test_he_reveals_nothing_to_someone_he_despises_or_distrusts(band):
    text = _system_text(_build(kind="meeting_status", band=band))

    assert "reveals nothing about his plans" in text


@pytest.mark.parametrize(
    "kind", ["bark", "hint", "mutter", "hurt", "teleport", "meeting_opening", "meeting_bond"]
)
def test_other_kinds_get_no_secrecy_rule(kind):
    band = None if kind in ("bark", "hint", "mutter") else "despised"

    assert "Secrecy:" not in _system_text(_build(kind=kind, band=band))


@pytest.mark.parametrize("band", ["despised", "distrusted", "neutral", "liked", "adored"])
def test_meeting_rude_is_about_the_player_leaving_and_follows_the_band_feeling(band):
    text = _system_text(_build(kind="meeting_rude", band=band))

    assert "walked away in the middle of the meeting he called" in text
    assert "cold and menacing when he despises or distrusts them" in text
    assert "hurt or disappointed when he likes or adores them" in text
    assert "Never mention his plan, a village, coordinates or secrets." in text
    assert "How he feels about this player:" in text


def test_meeting_rude_gets_no_secrecy_rule_and_keeps_the_profanity_level():
    messages = _build(kind="meeting_rude", band="despised", profanity="off")

    assert "Secrecy:" not in _system_text(messages)
    assert PROFANITY_RULES["off"] in [message.content for message in messages]


def test_the_meeting_opening_says_he_called_the_meeting():
    text = _system_text(_build(kind="meeting_opening", band="despised"))

    assert "HE summoned" in text
    assert "never write as if the player came to ask for something" in text


@pytest.mark.parametrize(
    "kind",
    [
        "meeting_opening",
        "meeting_status",
        "meeting_village",
        "meeting_bond",
        "meeting_independence",
        "meeting_closing",
        "meeting_rude",
    ],
)
def test_every_meeting_kind_asks_for_plain_lines_that_stand_alone(kind):
    assert MEETING_CLARITY in _system_text(_build(kind=kind, band="neutral"))


@pytest.mark.parametrize("kind", ["bark", "hint", "mutter", "hurt", "teleport"])
def test_the_other_kinds_get_no_meeting_clarity_rule(kind):
    band = None if kind in ("bark", "hint", "mutter") else "neutral"

    assert MEETING_CLARITY not in _system_text(_build(kind=kind, band=band))


@pytest.mark.parametrize("kind", ["bark", "hurt", "teleport", "meeting_status", "mutter"])
def test_no_kind_may_claim_weather_time_or_surroundings(kind):
    band = None if kind in ("bark", "mutter") else "neutral"

    assert WORLD_RULE in _system_text(_build(kind=kind, band=band))
