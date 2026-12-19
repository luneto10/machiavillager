import pytest

from machiavillager.application.meeting_prompt import (
    FORMAT_BRIEFS,
    MEETING_USER_MESSAGE,
    build_meeting_prompt,
)
from machiavillager.application.prompt_builder import PROFANITY_RULES
from machiavillager.application.prompt_parts import (
    DISSIDENT_RULE,
    SECRECY_RULES,
    WORLD_RULE,
    brand_rule,
)
from machiavillager.domain.protocol import MeetingNeededData

# Two phase sections, so the test can see that only the matching one reaches the prompt.
PERSONA = (
    "## Shared\nYou are a townsman.\n\n"
    "## Phase: seeds\nSEEDS_SECTION_MARK.\n\n"
    "## Phase: war\nWAR_SECTION_MARK.\n"
)


def _briefing(**fields) -> MeetingNeededData:
    base = {
        "meeting_id": "meet_01",
        "player_name": "Luciano",
        "phase": "seeds",
        "mood": "bored",
        "affinity": 35,
        "independence": 80,
        "stance": "undecided",
        "scheme": "legion",
        "topics": ["opening", "status", "bond", "closing"],
    }
    data = {**base, **fields}
    # A scheme of None means the mod did not send one: the key is left out, never sent as null.
    if data["scheme"] is None:
        del data["scheme"]
    return MeetingNeededData(**data)


# A talk that asks the question: it needs a village to point at, and a scheme for the post.
QUESTION_TOPICS = ["opening", "village", "question", "closing"]
VILLAGE = {"x": 120, "z": -340}
PLAN_LINE = (
    "His plan: the Emerald Empire, built as an empire held by an army: "
    "he wants generals and soldiers under his command."
)


def _prompt(briefing: MeetingNeededData, profanity: str = "mild") -> list:
    return build_meeting_prompt(PERSONA, briefing, language="en", profanity=profanity)


def _text(messages: list) -> str:
    return "\n".join(message.content for message in messages)


def test_rules_ask_for_one_line_per_topic_in_order():
    rules = _prompt(_briefing())[0].content

    assert "Write exactly 4 lines" in rules
    assert "IN THAT ORDER" in rules
    assert "in the language with tag en" in rules


def test_the_request_is_the_last_user_message():
    messages = _prompt(_briefing())

    assert messages[-1].role == "user"
    assert messages[-1].content == MEETING_USER_MESSAGE


def test_system_messages_keep_rules_persona_profanity_order():
    messages = _prompt(_briefing())
    system = [message.content for message in messages if message.role == "system"]

    assert "Write exactly" in system[0]
    assert "SEEDS_SECTION_MARK" in system[1]
    assert PROFANITY_RULES["mild"] == system[2]


def test_only_the_phase_section_reaches_the_prompt():
    text = _text(_prompt(_briefing(phase="seeds")))

    assert "SEEDS_SECTION_MARK" in text
    assert "WAR_SECTION_MARK" not in text


def test_topics_are_listed_in_the_order_they_are_spoken():
    facts = _prompt(_briefing())[3].content

    assert facts.index("1. opening") < facts.index("2. status")
    assert facts.index("2. status") < facts.index("3. bond")
    assert facts.index("3. bond") < facts.index("4. closing")


def test_real_affinity_and_independence_words_are_given():
    facts = _prompt(_briefing(affinity=35, independence=80))[3].content

    assert "you distrust them" in facts
    assert "you answer to no one" in facts
    assert "Player: Luciano." in facts


def test_secrecy_rule_follows_the_band():
    despised = _text(_prompt(_briefing(affinity=10)))
    neutral = _text(_prompt(_briefing(affinity=50)))

    assert SECRECY_RULES["despised"] in despised
    assert SECRECY_RULES["neutral"] in neutral
    assert SECRECY_RULES["neutral"] not in despised


def test_world_rule_is_in_the_rules():
    assert WORLD_RULE in _prompt(_briefing())[0].content


def test_village_numbers_are_given_when_the_talk_has_a_village():
    briefing = _briefing(
        topics=["opening", "village", "closing"],
        village={"x": 120, "z": -340},
    )
    text = _text(_prompt(briefing))

    assert "x 120, z -340" in text
    assert "2. village:" in text


def test_no_village_text_when_the_talk_has_no_village():
    text = _text(_prompt(_briefing())).lower()

    assert "village" not in text
    assert "-340" not in text


def test_profanity_rule_reaches_the_prompt_for_each_level():
    for level in PROFANITY_RULES:
        messages = _prompt(_briefing(), profanity=level)

        assert PROFANITY_RULES[level] in [message.content for message in messages]


def test_question_topic_is_listed_with_its_meaning():
    facts = _prompt(_briefing(topics=QUESTION_TOPICS, village=VILLAGE))[3].content

    assert "3. question: he asks the player" in facts
    assert "whether they join him in the Emerald Empire as the general" in facts


@pytest.mark.parametrize(
    ("scheme", "role"),
    [("legion", "general"), ("emerald_bank", "treasurer"), ("the_order", "prophet")],
)
def test_question_names_the_post_of_each_scheme(scheme: str, role: str):
    briefing = _briefing(topics=QUESTION_TOPICS, village=VILLAGE, scheme=scheme)

    assert f"as the {role}, named in the language of the talk" in _prompt(briefing)[3].content


def test_question_keeps_the_secrecy_rule_first_for_a_despised_player():
    text = _text(_prompt(_briefing(topics=QUESTION_TOPICS, village=VILLAGE, affinity=10)))

    assert SECRECY_RULES["despised"] in text
    assert "This secrecy rule wins over the topic meanings." in text


def test_plan_line_is_given_to_the_bands_that_may_hear_it():
    for affinity in (50, 70, 90):
        assert PLAN_LINE in _prompt(_briefing(affinity=affinity))[3].content


def test_plan_line_is_hidden_from_the_bands_that_hear_none_of_it():
    assert "His plan:" not in _text(_prompt(_briefing(affinity=10)))
    assert "His plan:" not in _text(_prompt(_briefing(affinity=30)))
    assert "His plan:" not in _text(_prompt(_briefing(affinity=90, stance="dissident")))


def test_ally_hears_the_plan_whatever_the_affinity():
    assert PLAN_LINE in _prompt(_briefing(affinity=10, stance="ally"))[3].content


def test_plan_line_is_absent_without_a_scheme():
    assert "His plan:" not in _text(_prompt(_briefing(affinity=90, scheme=None)))


def test_status_talks_about_the_plan_only_when_the_plan_is_shown():
    shown = _prompt(_briefing(affinity=50))[3].content
    hidden = _prompt(_briefing(affinity=10))[3].content

    assert "2. status: what he has been up to lately for his plan, fitting his phase." in shown
    assert "2. status: what he has been up to lately, fitting his phase." in hidden


def test_closing_meaning_says_it_must_not_repeat_the_question():
    facts = _prompt(_briefing(topics=QUESTION_TOPICS, village=VILLAGE))[3].content

    assert "he does not repeat it" in facts
    assert "whether or not the player answered" in facts


def test_stance_words_are_given_for_each_stance():
    words = {
        "undecided": "Toward his plan: has not decided.",
        "ally": "Toward his plan: is with him.",
        "dissident": "Toward his plan: this player turned down his proposal.",
    }
    for stance, line in words.items():
        assert line in _prompt(_briefing(stance=stance))[3].content


def test_dissident_is_told_the_player_refused_him_and_not_the_other_way_round():
    rules = _prompt(_briefing(affinity=90, stance="dissident"))[0].content

    assert DISSIDENT_RULE in rules
    assert "he never says that he refused" in rules
    assert "does not invite or insist" in rules
    assert SECRECY_RULES["despised"] in rules


@pytest.mark.parametrize("stance", ["undecided", "ally"])
def test_only_a_dissident_gets_the_dissident_rule(stance):
    assert DISSIDENT_RULE not in _text(_prompt(_briefing(stance=stance)))


def test_the_brand_is_spelled_the_same_way_in_portuguese_and_english():
    pt = build_meeting_prompt(PERSONA, _briefing(affinity=50), language="pt-BR", profanity="mild")
    en = _prompt(_briefing(affinity=50))

    assert brand_rule("pt-BR") in pt[0].content
    assert 'exactly as "Império Esmeralda"' in pt[0].content
    assert 'exactly as "the Emerald Empire"' in en[0].content


def test_the_brand_rule_is_left_out_when_the_plan_is_hidden_and_there_is_no_question():
    assert "Whenever you name his empire" not in _text(_prompt(_briefing(affinity=10)))


def test_the_brand_rule_is_given_when_the_question_names_the_empire():
    rules = _prompt(_briefing(topics=QUESTION_TOPICS, village=VILLAGE, affinity=10))[0].content

    assert "Whenever you name his empire" in rules


def test_ally_gets_the_adored_secrecy_rule_whatever_the_affinity():
    text = _text(_prompt(_briefing(affinity=10, stance="ally")))

    assert SECRECY_RULES["adored"] in text
    assert SECRECY_RULES["despised"] not in text


def test_dissident_gets_the_despised_secrecy_rule_whatever_the_affinity():
    text = _text(_prompt(_briefing(affinity=90, stance="dissident")))

    assert SECRECY_RULES["despised"] in text
    assert SECRECY_RULES["adored"] not in text


def test_undecided_keeps_the_affinity_secrecy_rule():
    text = _text(_prompt(_briefing(affinity=50, stance="undecided")))

    assert SECRECY_RULES["neutral"] in text


def test_a_resistance_player_is_never_called_an_ally():
    text = _text(_prompt(_briefing(side="resistance")))

    assert "Their side: RESISTANCE" in text
    assert "never calls them his ally" in text


def test_a_loyal_player_is_never_called_a_rebel():
    text = _text(_prompt(_briefing(side="loyal")))

    assert "Their side: LOYAL" in text and "never calls them a rebel" in text


def test_no_side_means_no_side_line():
    assert "Their side" not in _text(_prompt(_briefing()))


def test_the_ruler_is_named_when_a_player_holds_the_scepter():
    text = _text(_prompt(_briefing(ruler="Pat")))

    assert "held by Pat" in text and "plots to take it back" in text


def test_a_request_topic_without_a_request_is_a_plain_remark():
    briefing = _briefing(
        topics=["opening", "request", "closing"],
        request={"item": "minecraft:bread", "amount": 10},
    ).model_copy(update={"request": None})

    text = _text(_prompt(briefing))

    assert "never showing weakness" in text and "asks nothing of the player" in text


def test_a_resistance_player_never_sees_weakness():
    text = _text(_prompt(_briefing(side="resistance")))

    assert "never shows them weakness" in text


def test_a_traitor_is_confronted_not_treated_as_a_plain_rebel():
    text = _text(_prompt(_briefing(side="resistance", traitor=True)))

    assert "Their side: TRAITOR" in text
    assert "Their side: RESISTANCE" not in text


@pytest.mark.parametrize("format_name", ["anecdote", "gloat", "interrogation", "confession"])
def test_each_format_gives_its_tone_to_the_model(format_name):
    topic = format_name
    briefing = _briefing(topics=["opening", topic, "closing"], format=format_name)

    text = _text(_prompt(briefing))

    assert FORMAT_BRIEFS[format_name] in text
    assert f"{topic}:" in text


def test_recent_openings_are_handed_over_as_lines_not_to_copy():
    messages = build_meeting_prompt(
        "persona",
        _briefing(),
        language="English",
        profanity="off",
        recent_openings=["Sit, O Pagador de Paes", "Ah, you again"],
    )

    text = _text(messages)

    assert "Sit, O Pagador de Paes | Ah, you again" in text
    assert "same title" in text


def test_the_news_reach_the_facts_of_the_talk():
    from machiavillager.application.meeting_news import news_facts

    news = news_facts([(7, "Ana took the Scepter from him.")])

    facts = _text(
        build_meeting_prompt(PERSONA, _briefing(), language="en", profanity="mild", news=news)
    )

    assert "day 7: Ana took the Scepter from him." in facts
