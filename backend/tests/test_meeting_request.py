"""A request born in a meeting: its contract, the handler that writes and tracks it, its lines."""

import asyncio
from datetime import UTC, datetime
from typing import Any

import pytest
from fakes import FakeBridge
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.application.handle_lines_needed import fits_kind
from machiavillager.application.handle_meeting_needed import HandleMeetingNeeded
from machiavillager.application.line_batch_prompt import SITUATION_RULES
from machiavillager.application.ports import GoalSet, MeetingDraft, MeetingRequest
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    MeetingNeededData,
    MeetingNeededEvent,
    parse_message,
)

REQUEST_ID = "act_0123456789abcdef"
PERSONA = "## Shared\nYou are a townsman.\n"
REQUEST_TOPICS = ["opening", "status", "request", "closing"]
REQUEST_LINES = [
    "Luciano, sit down, we need to talk.",
    "I have been counting seeds all week.",
    "Bring me 10 bread within 2 days, or else.",
    "That is all, you may go.",
]


class FakeWriter:
    """Answers with the given draft, and records what it was asked."""

    def __init__(self, lines: list[str], request_days: int | None = None) -> None:
        self._draft = MeetingDraft(lines, request_days)
        self.requests: list[MeetingRequest] = []

    async def write_meeting(self, request: MeetingRequest) -> MeetingDraft:
        self.requests.append(request)
        return self._draft


class FakeGoals:
    """Stands in for the world store: writes goals and keeps the active ones."""

    def __init__(self, open_for: str | None = None) -> None:
        self.goals: list[dict[str, Any]] = []
        self.discarded: list[int] = []
        self._open_for = open_for
        self.due: dict[int, int] = {}

    def last_day(self) -> int | None:
        return 10

    def epithet(self, player: str) -> None:
        return None

    def chronicle_recent(self, limit: int) -> list[tuple[int, str]]:
        return []

    def set_due_day(self, goal_id: int, day: int) -> None:
        self.due[goal_id] = day

    def set_goal(
        self, text: str, player: str | None, item: str | None, amount: int | None
    ) -> GoalSet:
        goal_id = len(self.goals) + 1
        self.goals.append(
            {"id": goal_id, "text": text, "player": player, "item": item, "amount": amount}
        )
        return GoalSet(f"goal set: id {goal_id}", goal_id)

    def discard_goal(self, goal_id: int) -> None:
        self.discarded.append(goal_id)

    def active_goals(self) -> list[Any]:
        if self._open_for is None:
            return []
        return [type("Goal", (), {"player": self._open_for, "item": "minecraft:bread"})()]


def _event(
    topics: list[str] = REQUEST_TOPICS, request: dict | None = None, **extra: Any
) -> MeetingNeededEvent:
    fields: dict[str, Any] = {
        "meeting_id": "meet_01HZX8K2M9",
        "player_name": "Luciano",
        "phase": "seeds",
        "mood": "calm",
        "affinity": 62,
        "independence": 40,
        "stance": "undecided",
        "topics": topics,
        **extra,
    }
    if request is not None:
        fields["request"] = request
    return MeetingNeededEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_01HZX8K2M9",
        event="meeting_needed",
        occurred_at=datetime(2026, 10, 18, 12, 0, tzinfo=UTC),
        data=MeetingNeededData(**fields),
    )


def _handler(
    writer: FakeWriter, bridge: FakeBridge, goals: FakeGoals | None
) -> HandleMeetingNeeded:
    return HandleMeetingNeeded(
        writer,
        bridge,
        lambda: REQUEST_ID,
        lambda: PERSONA,
        lambda: 1000.0,
        language=lambda: "en",
        profanity=lambda: "mild",
        meetings_per_hour=12,
        memories=goals,
    )


def _run(handler: HandleMeetingNeeded, event: MeetingNeededEvent) -> None:
    asyncio.run(handler(event))


def _example(name: str) -> str:
    return (VALID_DIR / name).read_text(encoding="utf-8")


# The contract: a request needs its topic, a last request is optional, nothing is guessed.


def test_request_example_parses_as_a_meeting_with_a_request():
    message = parse_message(_example("event_meeting_needed_request.json"))

    assert message.data.request.item == "minecraft:bread"
    assert message.data.request.amount == 10


def test_last_request_example_parses_with_its_outcome():
    message = parse_message(_example("event_meeting_needed_last_request.json"))

    assert message.data.last_request.outcome == "failed"
    assert message.data.request is None


def test_request_topic_without_request_is_rejected():
    with pytest.raises(ValidationError, match="request is required"):
        _event(topics=REQUEST_TOPICS, request=None)


def test_request_without_request_topic_is_rejected():
    with pytest.raises(ValidationError, match="request must be omitted"):
        _event(
            topics=["opening", "status", "closing"],
            request={"item": "minecraft:bread", "amount": 10},
        )


def test_request_and_debt_together_are_rejected():
    with pytest.raises(ValidationError, match="cannot be in topics together"):
        _event(
            topics=["opening", "request", "debt", "closing"],
            request={"item": "minecraft:bread", "amount": 10},
            debt={"item": "minecraft:bread", "owed": 4, "paid": 0},
        )


@pytest.mark.parametrize("amount", [0, 65])
def test_request_amount_outside_one_to_sixty_four_is_rejected(amount: int):
    with pytest.raises(ValidationError):
        _event(request={"item": "minecraft:bread", "amount": amount})


def test_request_item_that_is_not_an_item_id_is_rejected():
    with pytest.raises(ValidationError):
        _event(request={"item": "Diamond Block", "amount": 10})


def test_last_request_with_an_unknown_outcome_is_rejected():
    with pytest.raises(ValidationError):
        _event(
            topics=["opening", "closing"],
            last_request={"item": "minecraft:bread", "outcome": "pending"},
        )


def test_last_request_null_is_rejected():
    with pytest.raises(ValidationError):
        _event(topics=["opening", "closing"], last_request=None)


# The handler: the goal is written and tracked, with the model's days or the default ones.


def test_the_request_becomes_a_goal_tracked_with_the_days_the_model_picked():
    goals, bridge = FakeGoals(), FakeBridge()
    writer = FakeWriter(REQUEST_LINES, request_days=2)

    _run(_handler(writer, bridge, goals), _event(request={"item": "minecraft:bread", "amount": 10}))

    assert goals.goals == [
        {
            "id": 1,
            "text": "bread for the village",
            "player": "Luciano",
            "item": "minecraft:bread",
            "amount": 10,
        }
    ]
    track = bridge.actions[0]
    assert track.action == "track_debt"
    assert (track.args.goal_id, track.args.player_name, track.args.item) == (
        1,
        "Luciano",
        "minecraft:bread",
    )
    assert (track.args.amount, track.args.days) == (10, 2)
    assert [action.action for action in bridge.actions] == ["track_debt", "deliver_meeting"]
    # Dated from the last game day seen in chat (10 in the fake): due on day 12.
    assert goals.due == {1: 12}


def test_the_default_days_apply_when_the_model_omits_them():
    goals, bridge = FakeGoals(), FakeBridge()
    lines = list(REQUEST_LINES)
    # Ten items get one day by the default rule, so the line must say one day.
    lines[2] = "Bring me 10 bread within 1 day, or else."

    _run(
        _handler(FakeWriter(lines), bridge, goals),
        _event(request={"item": "minecraft:bread", "amount": 10}),
    )

    assert bridge.actions[0].args.days == 1
    assert bridge.actions[-1].action == "deliver_meeting"


def test_a_talk_whose_request_line_names_the_wrong_days_is_not_sent():
    goals, bridge = FakeGoals(), FakeBridge()
    # The model picked 2 days but the line says 5: the player must hear the real deadline.
    lines = list(REQUEST_LINES)
    lines[2] = "Bring me 10 bread within 5 days, or else."

    _run(
        _handler(FakeWriter(lines, request_days=2), bridge, goals),
        _event(request={"item": "minecraft:bread", "amount": 10}),
    )

    assert bridge.actions == []
    assert goals.goals == []


def test_a_request_the_game_refuses_is_dropped_and_the_talk_is_not_sent():
    goals = FakeGoals()
    bridge = FakeBridge(status="failed")

    _run(
        _handler(FakeWriter(REQUEST_LINES, request_days=2), bridge, goals),
        _event(request={"item": "minecraft:bread", "amount": 10}),
    )

    assert goals.discarded == [1]
    assert [action.action for action in bridge.actions] == ["track_debt"]


def test_no_open_request_store_still_sends_the_talk_with_a_plain_remark():
    bridge = FakeBridge()

    _run(
        _handler(FakeWriter(REQUEST_LINES, request_days=2), bridge, None),
        _event(request={"item": "minecraft:bread", "amount": 10}),
    )

    assert [action.action for action in bridge.actions] == ["deliver_meeting"]


def test_a_player_who_already_owes_a_request_gets_no_second_one_but_still_a_talk():
    goals, bridge = FakeGoals(open_for="Luciano"), FakeBridge()

    _run(
        _handler(FakeWriter(REQUEST_LINES, request_days=2), bridge, goals),
        _event(request={"item": "minecraft:bread", "amount": 10}),
    )

    assert goals.goals == []
    assert [action.action for action in bridge.actions] == ["deliver_meeting"]


def test_a_talk_without_a_request_writes_no_goal():
    goals, bridge = FakeGoals(), FakeBridge()
    lines = [
        "Luciano, sit down.",
        "I have been counting seeds all week.",
        "That is all, you may go.",
    ]

    _run(
        _handler(FakeWriter(lines), bridge, goals),
        _event(topics=["opening", "status", "closing"]),
    )

    assert goals.goals == []
    assert [action.action for action in bridge.actions] == ["deliver_meeting"]


# The line pools: a line about a request that ended names the player, as the debtor's does.


@pytest.mark.parametrize("situation", ["failed_request_near", "delivered_request_near"])
def test_a_request_situation_line_must_name_the_player(situation: str):
    assert fits_kind("mutter", "{player}, the bread was late, and you know it.", situation)
    assert not fits_kind("mutter", "The bread was late, and everyone knows it.", situation)


@pytest.mark.parametrize("situation", ["failed_request_near", "delivered_request_near"])
def test_a_request_situation_has_its_own_prompt_rule(situation: str):
    assert situation in SITUATION_RULES
    assert "{player}" in SITUATION_RULES[situation]
