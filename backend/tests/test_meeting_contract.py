import pytest
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.domain.protocol import (
    DeliverMeetingAction,
    DeliverMeetingArgs,
    MeetingNeededData,
    MeetingNeededEvent,
    parse_message,
)

MEETING_EXAMPLES = (
    ("event_meeting_needed.json", MeetingNeededEvent),
    ("event_meeting_needed_no_village.json", MeetingNeededEvent),
    ("event_meeting_needed_gossip.json", MeetingNeededEvent),
    ("action_deliver_meeting.json", DeliverMeetingAction),
)


def _data(**fields) -> dict:
    # A valid meeting with no village, so each test changes only the field it is about.
    base = {
        "meeting_id": "meet_01",
        "player_name": "Luciano",
        "phase": "seeds",
        "mood": "calm",
        "affinity": 50,
        "independence": 20,
        "stance": "undecided",
        "topics": ["opening", "status", "closing"],
    }
    return {**base, **fields}


@pytest.mark.parametrize(("name", "model"), MEETING_EXAMPLES)
def test_meeting_examples_parse_as_their_message(name: str, model: type):
    # The parser picks the class from the event or action name, so each must land on its own model.
    raw = (VALID_DIR / name).read_text(encoding="utf-8")

    assert isinstance(parse_message(raw), model)


def test_topics_must_start_with_opening():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(topics=["status", "closing"]))


def test_topics_must_end_with_closing():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(topics=["opening", "status"]))


def test_topics_must_not_repeat():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(topics=["opening", "bond", "bond", "closing"]))


def test_one_topic_is_too_few():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(topics=["opening"]))


def test_nine_topics_are_too_many():
    topics = [
        "opening",
        "status",
        "bond",
        "independence",
        "status",
        "bond",
        "question",
        "closing",
        "closing",
    ]
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(topics=topics))


def test_eight_distinct_topics_are_accepted_with_every_part():
    topics = [
        "opening",
        "status",
        "village",
        "gossip",
        "bond",
        "independence",
        "question",
        "closing",
    ]
    data = MeetingNeededData(
        **_data(topics=topics, village={"x": 1, "z": 2}, scheme="legion", gossip_about="Ana")
    )

    assert len(data.topics) == 8


def test_village_topic_without_village_is_rejected():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(topics=["opening", "village", "closing"]))


def test_village_without_village_topic_is_rejected():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(village={"x": 1, "z": 2}))


def test_village_with_village_topic_is_accepted():
    data = MeetingNeededData(
        **_data(topics=["opening", "village", "closing"], village={"x": 120, "z": -340})
    )

    assert (data.village.x, data.village.z) == (120, -340)


def test_village_null_is_rejected():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(village=None))


def test_affinity_outside_zero_to_hundred_is_rejected():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(affinity=101))


def test_unknown_topic_is_rejected():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(topics=["opening", "rumour", "closing"]))


def test_gossip_topic_with_gossip_about_is_accepted():
    data = MeetingNeededData(**_data(topics=["opening", "gossip", "closing"], gossip_about="Ana"))

    assert data.gossip_about == "Ana"


def test_gossip_topic_without_gossip_about_is_rejected():
    with pytest.raises(ValidationError, match="gossip_about is required"):
        MeetingNeededData(**_data(topics=["opening", "gossip", "closing"]))


def test_gossip_about_without_gossip_topic_is_rejected():
    with pytest.raises(ValidationError, match="gossip_about must be omitted"):
        MeetingNeededData(**_data(gossip_about="Ana"))


def test_gossip_about_null_is_rejected():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(topics=["opening", "gossip", "closing"], gossip_about=None))


def test_gossip_about_must_be_a_minecraft_name():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(topics=["opening", "gossip", "closing"], gossip_about="<b>Ana"))


def test_gossip_meeting_example_parses_with_its_name():
    raw = (VALID_DIR / "event_meeting_needed_gossip.json").read_text(encoding="utf-8")
    event = parse_message(raw)

    assert isinstance(event, MeetingNeededEvent)
    assert event.data.gossip_about == "Ana"


def test_meeting_id_longer_than_64_is_rejected():
    with pytest.raises(ValidationError):
        MeetingNeededData(**_data(meeting_id="m" * 65))


def test_deliver_meeting_needs_two_to_eight_lines():
    args = {"meeting_id": "meet_01", "lines": ["Hi."]}
    with pytest.raises(ValidationError):
        DeliverMeetingArgs(**args)
    assert len(DeliverMeetingArgs(**{**args, "lines": ["Hi."] * 8}).lines) == 8
    with pytest.raises(ValidationError):
        DeliverMeetingArgs(**{**args, "lines": ["Hi."] * 9})


def test_deliver_meeting_line_of_201_characters_is_rejected():
    with pytest.raises(ValidationError):
        DeliverMeetingArgs(meeting_id="meet_01", lines=["x" * 201, "Hi."])


def test_deliver_meeting_line_of_200_characters_is_accepted():
    args = DeliverMeetingArgs(meeting_id="meet_01", lines=["x" * 200, "Hi."])

    assert len(args.lines[0]) == 200
