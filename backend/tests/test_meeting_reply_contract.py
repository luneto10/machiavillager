"""Contract rules for the stance, the closing question, the meeting reply and player_chat stance."""

from uuid import UUID

import pytest
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.domain.protocol import (
    DeliverMeetingReplyAction,
    DeliverMeetingReplyArgs,
    MeetingNeededData,
    MeetingNeededEvent,
    MeetingReplyData,
    MeetingReplyEvent,
    PlayerChatData,
    PlayerChatEvent,
    parse_message,
)

PLAYER = UUID("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69")


def _meeting(**fields) -> dict:
    # A valid meeting that asks the question: it has a village and a scheme. Each test changes only
    # the field it is about.
    base = {
        "meeting_id": "meet_01",
        "player_name": "Luciano",
        "phase": "seeds",
        "mood": "calm",
        "affinity": 50,
        "independence": 20,
        "stance": "undecided",
        "scheme": "legion",
        "village": {"x": 120, "z": -340},
        "topics": ["opening", "village", "question", "closing"],
    }
    return {**base, **fields}


def _reply(**fields) -> dict:
    base = {
        "meeting_id": "meet_01",
        "player_name": "Luciano",
        "phase": "seeds",
        "mood": "calm",
        "affinity": 50,
        "independence": 20,
        "stance": "ally",
        "text": "yes, I am in",
        "talk": ["Sit down.", "I have been busy."],
    }
    return {**base, **fields}


def _chat(**fields) -> dict:
    base = {
        "player_uuid": PLAYER,
        "player_name": "Luciano",
        "text": "hi",
        "addressed": "near",
    }
    return {**base, **fields}


# The question topic.


def test_question_as_second_to_last_topic_is_accepted():
    data = MeetingNeededData(
        **_meeting(topics=["opening", "status", "village", "question", "closing"])
    )

    assert data.topics[-2] == "question"


def test_question_right_after_village_is_accepted_when_closing_follows():
    data = MeetingNeededData(**_meeting(topics=["opening", "village", "question", "closing"]))

    assert data.topics == ["opening", "village", "question", "closing"]


def test_question_not_second_to_last_is_rejected():
    topics = ["opening", "question", "village", "status", "closing"]
    with pytest.raises(ValidationError):
        MeetingNeededData(**_meeting(topics=topics))


def test_question_as_last_topic_is_rejected():
    topics = ["opening", "status", "village", "closing", "question"]
    with pytest.raises(ValidationError):
        MeetingNeededData(**_meeting(topics=topics))


# The scheme: the plan the world rolled. Required to ask the question, optional otherwise.


def test_question_without_scheme_is_rejected():
    fields = _meeting()
    del fields["scheme"]

    with pytest.raises(ValidationError, match="scheme is required"):
        MeetingNeededData(**fields)


def test_question_without_village_is_rejected():
    fields = _meeting(topics=["opening", "status", "question", "closing"])
    del fields["village"]

    with pytest.raises(ValidationError, match="village is required"):
        MeetingNeededData(**fields)


def test_question_with_village_but_no_village_topic_is_rejected():
    # The village field goes with the village topic, so a question needs both.
    with pytest.raises(ValidationError, match="village must be omitted"):
        MeetingNeededData(**_meeting(topics=["opening", "status", "question", "closing"]))


def test_meeting_without_question_needs_no_scheme_and_no_village():
    fields = _meeting(topics=["opening", "status", "closing"])
    del fields["scheme"]
    del fields["village"]

    assert MeetingNeededData(**fields).scheme is None


@pytest.mark.parametrize("scheme", ["legion", "emerald_bank", "the_order"])
def test_each_scheme_value_is_accepted_on_meeting(scheme: str):
    assert MeetingNeededData(**_meeting(scheme=scheme)).scheme == scheme


def test_unknown_scheme_is_rejected_on_meeting():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_meeting(scheme="republic"))


def test_explicit_null_scheme_is_rejected_on_meeting():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_meeting(scheme=None))


def test_reply_scheme_is_optional():
    assert MeetingReplyData(**_reply()).scheme is None


@pytest.mark.parametrize("scheme", ["legion", "emerald_bank", "the_order"])
def test_each_scheme_value_is_accepted_on_reply(scheme: str):
    assert MeetingReplyData(**_reply(scheme=scheme)).scheme == scheme


def test_reply_unknown_or_null_scheme_is_rejected():
    with pytest.raises(ValidationError):
        MeetingReplyData(**_reply(scheme="republic"))
    with pytest.raises(ValidationError):
        MeetingReplyData(**_reply(scheme=None))


def test_seven_topics_are_accepted_when_the_village_is_given():
    topics = ["opening", "status", "village", "bond", "independence", "question", "closing"]
    data = MeetingNeededData(**_meeting(topics=topics, village={"x": 1, "z": 2}))

    assert len(data.topics) == 7


def test_question_topic_is_a_known_topic_name():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_meeting(topics=["opening", "ask", "closing"]))


# The stance on the meeting.


def test_missing_stance_is_rejected():
    fields = _meeting()
    del fields["stance"]

    with pytest.raises(ValidationError):
        MeetingNeededData(**fields)


@pytest.mark.parametrize("stance", ["undecided", "ally", "dissident"])
def test_each_stance_value_is_accepted(stance: str):
    assert MeetingNeededData(**_meeting(stance=stance)).stance == stance


def test_unknown_stance_is_rejected():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_meeting(stance="neutral"))


# The meeting reply event and its data.


def test_reply_data_is_accepted():
    data = MeetingReplyData(**_reply())

    assert data.stance == "ally"
    assert len(data.talk) == 2


def test_reply_talk_needs_one_to_eight_lines():
    with pytest.raises(ValidationError):
        MeetingReplyData(**_reply(talk=[]))
    with pytest.raises(ValidationError):
        MeetingReplyData(**_reply(talk=["Hi."] * 9))
    assert len(MeetingReplyData(**_reply(talk=["Hi."] * 8)).talk) == 8


def test_reply_talk_line_of_201_characters_is_rejected():
    with pytest.raises(ValidationError):
        MeetingReplyData(**_reply(talk=["x" * 201]))


def test_reply_text_is_limited_like_chat_text():
    assert len(MeetingReplyData(**_reply(text="x" * 256)).text) == 256
    with pytest.raises(ValidationError):
        MeetingReplyData(**_reply(text="x" * 257))
    with pytest.raises(ValidationError):
        MeetingReplyData(**_reply(text=""))


def test_reply_without_stance_is_rejected():
    fields = _reply()
    del fields["stance"]

    with pytest.raises(ValidationError):
        MeetingReplyData(**fields)


def test_reply_unknown_field_is_rejected():
    with pytest.raises(ValidationError):
        MeetingReplyData(**_reply(answer="agree"))


def test_reply_event_from_the_shared_example_parses():
    raw = (VALID_DIR / "event_meeting_reply.json").read_text(encoding="utf-8")

    assert isinstance(parse_message(raw), MeetingReplyEvent)


# The answer action.


def test_deliver_meeting_reply_args_accept_each_answer():
    for answer in ("agree", "refuse", "unsure"):
        args = DeliverMeetingReplyArgs(meeting_id="meet_01", answer=answer, line="Fine.")

        assert args.answer == answer


def test_deliver_meeting_reply_unknown_answer_is_rejected():
    with pytest.raises(ValidationError):
        DeliverMeetingReplyArgs(meeting_id="meet_01", answer="maybe", line="Fine.")


def test_deliver_meeting_reply_line_limits_are_one_to_two_hundred():
    with pytest.raises(ValidationError):
        DeliverMeetingReplyArgs(meeting_id="meet_01", answer="agree", line="")
    with pytest.raises(ValidationError):
        DeliverMeetingReplyArgs(meeting_id="meet_01", answer="agree", line="x" * 201)
    args = DeliverMeetingReplyArgs(meeting_id="meet_01", answer="agree", line="x" * 200)
    assert len(args.line) == 200


def test_deliver_meeting_reply_action_example_parses():
    raw = (VALID_DIR / "action_deliver_meeting_reply.json").read_text(encoding="utf-8")

    assert isinstance(parse_message(raw), DeliverMeetingReplyAction)


# The optional stance on player_chat.


def test_player_chat_without_stance_is_accepted():
    assert PlayerChatData(**_chat()).stance is None


@pytest.mark.parametrize("stance", ["undecided", "ally", "dissident"])
def test_player_chat_with_each_stance_is_accepted(stance: str):
    assert PlayerChatData(**_chat(stance=stance)).stance == stance


def test_player_chat_unknown_stance_is_rejected():
    with pytest.raises(ValidationError):
        PlayerChatData(**_chat(stance="boss"))


def test_player_chat_explicit_null_stance_is_rejected():
    with pytest.raises(ValidationError):
        PlayerChatData(**_chat(stance=None))


# The optional scheme on player_chat.


def test_player_chat_without_scheme_is_accepted():
    assert PlayerChatData(**_chat()).scheme is None


@pytest.mark.parametrize("scheme", ["legion", "emerald_bank", "the_order"])
def test_player_chat_with_each_scheme_is_accepted(scheme: str):
    assert PlayerChatData(**_chat(scheme=scheme)).scheme == scheme


def test_player_chat_unknown_or_null_scheme_is_rejected():
    with pytest.raises(ValidationError):
        PlayerChatData(**_chat(scheme="republic"))
    with pytest.raises(ValidationError):
        PlayerChatData(**_chat(scheme=None))


# The examples with a scheme parse as their own message.


@pytest.mark.parametrize(
    ("name", "model"),
    [
        ("event_meeting_needed_question.json", MeetingNeededEvent),
        ("event_meeting_reply_with_scheme.json", MeetingReplyEvent),
        ("event_player_chat_with_scheme.json", PlayerChatEvent),
    ],
)
def test_scheme_examples_parse_as_their_message(name: str, model: type):
    raw = (VALID_DIR / name).read_text(encoding="utf-8")

    assert isinstance(parse_message(raw), model)
