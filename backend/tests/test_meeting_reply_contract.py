"""Contract rules for the stance, the closing question, the meeting reply and player_chat stance."""

from uuid import UUID

import pytest
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.domain.protocol import (
    DeliverMeetingReplyAction,
    DeliverMeetingReplyArgs,
    MeetingNeededData,
    MeetingReplyData,
    MeetingReplyEvent,
    PlayerChatData,
    parse_message,
)

PLAYER = UUID("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69")


def _meeting(**fields) -> dict:
    # A valid meeting with no village; each test changes only the field it is about.
    base = {
        "meeting_id": "meet_01",
        "player_name": "Luciano",
        "phase": "seeds",
        "mood": "calm",
        "affinity": 50,
        "independence": 20,
        "stance": "undecided",
        "topics": ["opening", "status", "question", "closing"],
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
    data = MeetingNeededData(**_meeting(topics=["opening", "status", "question", "closing"]))

    assert data.topics[-2] == "question"


def test_question_right_after_opening_is_accepted_when_closing_follows():
    data = MeetingNeededData(**_meeting(topics=["opening", "question", "closing"]))

    assert data.topics == ["opening", "question", "closing"]


def test_question_not_second_to_last_is_rejected():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_meeting(topics=["opening", "question", "status", "closing"]))


def test_question_as_last_topic_is_rejected():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_meeting(topics=["opening", "status", "closing", "question"]))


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


def test_reply_talk_needs_one_to_seven_lines():
    with pytest.raises(ValidationError):
        MeetingReplyData(**_reply(talk=[]))
    with pytest.raises(ValidationError):
        MeetingReplyData(**_reply(talk=["Hi."] * 8))
    assert len(MeetingReplyData(**_reply(talk=["Hi."] * 7)).talk) == 7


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
