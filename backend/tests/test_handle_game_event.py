import asyncio
from datetime import UTC, datetime
from uuid import UUID

from fakes import FakeClock

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.handle_game_event import HandleGameEvent
from machiavillager.application.prompt_builder import ConversationLine
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    GameEventData,
    GameEventEvent,
)

PLAYER = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"
KEY = f"player:{PLAYER}"


def _event(kind: str = "hit", name: str = "Luciano") -> GameEventEvent:
    return GameEventEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_test00000004",
        event="game_event",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=GameEventData(player_uuid=UUID(PLAYER), player_name=name, kind=kind),
    )


def _handle(event: GameEventEvent, store: ConversationStore, clock: FakeClock) -> None:
    asyncio.run(HandleGameEvent(store, clock)(event))


def test_a_hit_is_remembered_as_a_system_line_in_the_players_thread():
    store = ConversationStore()

    _handle(_event("hit"), store, FakeClock())

    assert store.recent(KEY, now=1000.0) == [
        ConversationLine("Luciano", "Luciano hit you.", from_npc=False, system=True)
    ]


def test_a_death_is_remembered_as_a_system_line():
    store = ConversationStore()

    _handle(_event("player_died"), store, FakeClock())

    assert [line.text for line in store.recent(KEY, now=1000.0)] == ["Luciano died."]


def test_a_game_event_does_not_count_as_the_player_speaking():
    store = ConversationStore()
    store.add(KEY, ConversationLine("Luciano", "hi", from_npc=False), now=0.0)
    store.add(KEY, ConversationLine("Luciano", "hello", from_npc=False), now=10.0)

    _handle(_event("hit"), store, FakeClock(now=50.0))

    # The gap is still the 10 s between the two chat lines, not reset or measured to the hit.
    assert store.gap_seconds(KEY) == 10.0


def test_his_death_names_the_killer():
    store = ConversationStore()

    _handle(_event("killed_him"), store, FakeClock())

    assert [line.text for line in store.recent(KEY, now=1000.0)] == [
        "Luciano killed you. You came back, and you remember who did it."
    ]


def test_an_accepted_gift_is_remembered():
    store = ConversationStore()

    _handle(_event("gave_gift"), store, FakeClock())

    assert [line.text for line in store.recent(KEY, now=1000.0)] == [
        "Luciano gave you a pumpkin pie."
    ]


def test_a_coup_is_remembered_with_who_took_the_scepter():
    store = ConversationStore()

    _handle(_event("took_scepter"), store, FakeClock())

    [line] = store.recent(KEY, now=1000.0)
    assert "Luciano took the Scepter" in line.text and "plot your return" in line.text


def test_losing_the_scepter_is_remembered():
    store = ConversationStore()

    _handle(_event("lost_scepter"), store, FakeClock())

    [line] = store.recent(KEY, now=1000.0)
    assert line.text.startswith("Luciano lost the Scepter")
