from machiavillager.application.line_batch_prompt import SECRECY_RULES, WORLD_RULE
from machiavillager.application.meeting_prompt import MEETING_USER_MESSAGE, build_meeting_prompt
from machiavillager.application.prompt_builder import PROFANITY_RULES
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
        "topics": ["opening", "status", "bond", "closing"],
    }
    return MeetingNeededData(**{**base, **fields})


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
