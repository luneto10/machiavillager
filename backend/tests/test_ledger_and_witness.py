import asyncio
import json
from datetime import UTC, datetime
from pathlib import Path
from uuid import UUID

import pytest
from fakes import FakeBridge, FakeClock
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.handle_game_event import HandleGameEvent
from machiavillager.application.line_batch_prompt import SITUATION_RULES
from machiavillager.application.meeting_prompt import build_meeting_prompt
from machiavillager.application.ports import BridgeUnavailable
from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.domain.ledger import ledger_facts
from machiavillager.domain.line_kinds import PLAYER_SITUATIONS
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    GameEventData,
    GameEventEvent,
    MeetingNeededEvent,
    PlayerChatEvent,
    parse_message,
)
from machiavillager.domain.protocol.common import PlayerLedger

PLAYER = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"
KEY = f"player:{PLAYER}"
EXAMPLES = Path(VALID_DIR)


def _example(name: str) -> dict:
    return json.loads((EXAMPLES / name).read_text(encoding="utf-8"))


def _parse(message: dict):
    return parse_message(json.dumps(message))


def _ledger(**fields: int) -> PlayerLedger:
    counts = {
        "killed_him": 0,
        "gifts": 0,
        "requests_delivered": 0,
        "requests_failed": 0,
        "player_deaths": 0,
        "days_since_first_met": 0,
        "days_since_last_seen": 0,
    }
    return PlayerLedger(**(counts | fields))


def _game_event(kind: str, count: int | None = None) -> GameEventEvent:
    return GameEventEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_test00000009",
        event="game_event",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=GameEventData(player_uuid=UUID(PLAYER), player_name="Luciano", kind=kind, count=count),
    )


def _handle(event: GameEventEvent, bridge: FakeBridge | None = None) -> ConversationStore:
    store = ConversationStore()
    handler = HandleGameEvent(
        store,
        FakeClock(),
        bridge=bridge,
        new_request_id=lambda: "act_test00000009",
    )
    asyncio.run(handler(event))
    return store


# The ledger line: the counts he keeps, in words, and the rule that makes them facts.


def test_the_ledger_line_names_each_count_and_when_the_player_was_last_seen():
    ledger = _ledger(killed_him=3, gifts=2, requests_failed=1, days_since_last_seen=1)

    assert ledger_facts("luneto10", ledger) == [
        "Record with luneto10: killed you 3 times, 2 gifts, 1 request failed, last seen 1 day ago. "
        "These are facts: quote the exact numbers if it fits, and never let a claim of theirs "
        "contradict them."
    ]


def test_a_single_count_is_written_in_the_singular_and_today_is_today():
    ledger = _ledger(
        killed_him=1, gifts=1, requests_delivered=1, requests_failed=1, player_deaths=1
    )

    [line] = ledger_facts("Ana", ledger)

    assert line.startswith(
        "Record with Ana: killed you 1 time, 1 gift, 1 request delivered, 1 request failed, "
        "died 1 time, last seen today."
    )


def test_an_empty_or_missing_ledger_adds_no_line():
    assert ledger_facts("Ana", _ledger()) == []
    assert ledger_facts("Ana", None) == []


# The contract: the ledger on chat and meeting events, and the witnessed game events.


def test_a_chat_with_a_ledger_parses_and_keeps_its_counts():
    event = _parse(_example("event_player_chat_with_ledger.json"))

    assert isinstance(event, PlayerChatEvent)
    assert event.data.ledger is not None
    assert event.data.ledger.killed_him == 3
    assert event.data.ledger.days_since_last_seen == 1


def test_a_chat_without_a_ledger_still_parses_with_none():
    event = _parse(_example("event_player_chat.json"))

    assert event.data.ledger is None


def test_a_meeting_with_a_ledger_parses_and_keeps_its_counts():
    event = _parse(_example("event_meeting_needed_with_ledger.json"))

    assert isinstance(event, MeetingNeededEvent)
    assert event.data.ledger.requests_failed == 1


def test_a_null_ledger_is_refused():
    message = _example("event_player_chat_with_ledger.json")
    message["data"]["ledger"] = None

    with pytest.raises(ValidationError):
        _parse(message)


def test_a_negative_ledger_count_is_refused():
    message = _example("event_player_chat_with_ledger.json")
    message["data"]["ledger"]["gifts"] = -1

    with pytest.raises(ValidationError):
        _parse(message)


@pytest.mark.parametrize(
    "name",
    [
        "game_event_villager_killed.json",
        "game_event_iron_golem_killed.json",
        "game_event_blocks_broken.json",
    ],
)
def test_the_witnessed_game_events_match_the_contract(name: str):
    assert isinstance(_parse(_example(name)), GameEventEvent)


def test_a_witnessed_kind_without_a_count_is_refused():
    message = _example("game_event_villager_killed.json")
    del message["data"]["count"]

    with pytest.raises(ValidationError):
        _parse(message)


def test_a_count_on_an_unwitnessed_kind_is_refused():
    message = _example("game_event_hit.json")
    message["data"]["count"] = 1

    with pytest.raises(ValidationError):
        _parse(message)


def test_a_zero_blocks_broken_count_is_refused():
    message = _example("game_event_blocks_broken.json")
    message["data"]["count"] = 0

    with pytest.raises(ValidationError):
        _parse(message)


# What he does with a witnessed event: a line in the player's thread and a feeling change.


def test_a_villager_kill_is_remembered_in_the_players_thread():
    store = _handle(_game_event("villager_killed", 1))

    assert store.recent(KEY, now=1000.0) == [
        ConversationLine("Luciano", "You saw Luciano kill a villager.", from_npc=False, system=True)
    ]


def test_blocks_broken_is_remembered_with_its_count():
    store = _handle(_game_event("blocks_broken", 24))

    assert [line.text for line in store.recent(KEY, now=1000.0)] == [
        "You saw Luciano break 24 blocks near you."
    ]


def test_a_villager_kill_lowers_his_feeling_by_eight():
    bridge = FakeBridge()

    _handle(_game_event("villager_killed", 1), bridge)

    [action] = bridge.actions
    assert action.action == "suggest_relationship"
    assert action.args.affinity_delta == -8
    assert str(action.args.player) == PLAYER


def test_an_iron_golem_kill_lowers_his_feeling_by_six():
    bridge = FakeBridge()

    _handle(_game_event("iron_golem_killed", 1), bridge)

    assert bridge.actions[0].args.affinity_delta == -6


def test_breaking_fewer_than_twenty_blocks_changes_no_feeling():
    bridge = FakeBridge()

    _handle(_game_event("blocks_broken", 19), bridge)

    assert bridge.actions == []


def test_breaking_twenty_blocks_lowers_his_feeling_by_two():
    bridge = FakeBridge()

    _handle(_game_event("blocks_broken", 20), bridge)

    assert bridge.actions[0].args.affinity_delta == -2


def test_no_mod_connected_still_keeps_the_line():
    bridge = FakeBridge(error=BridgeUnavailable())

    store = _handle(_game_event("villager_killed", 1), bridge)

    assert len(store.recent(KEY, now=1000.0)) == 1


# The returned situation: named in every line, and given its own rule.


def test_the_returned_situation_names_the_player_in_every_line():
    assert "returned_near" in PLAYER_SITUATIONS
    assert "{player}" in SITUATION_RULES["returned_near"]


# The prompt: the record reaches the meeting talk only when there is one.


def test_a_meeting_prompt_carries_the_record_when_there_is_one():
    briefing = _parse(_example("event_meeting_needed_with_ledger.json")).data

    messages = build_meeting_prompt("persona", briefing, language="en", profanity="mild")

    assert any(
        "Record with luneto10: killed you 3 times, 2 gifts, 1 request failed" in message.content
        for message in messages
    )


def test_a_meeting_prompt_without_a_ledger_carries_no_record():
    briefing = _parse(_example("event_meeting_needed.json")).data

    messages = build_meeting_prompt("persona", briefing, language="en", profanity="mild")

    assert not any("Record with" in message.content for message in messages)
