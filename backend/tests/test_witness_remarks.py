import asyncio
from datetime import UTC, datetime
from uuid import UUID

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.handle_game_event import HandleGameEvent
from machiavillager.application.ports import BridgeUnavailable
from machiavillager.domain.protocol import GameEventData, GameEventEvent
from machiavillager.domain.witness_remarks import witness_remark

PLAYER = "11111111-1111-1111-1111-111111111111"


class _Bridge:
    def __init__(self, fail: bool = False) -> None:
        self.actions: list = []
        self._fail = fail

    async def request(self, action):
        if self._fail:
            raise BridgeUnavailable
        self.actions.append(action)
        return type("Status", (), {"status": "succeeded"})()


def _event(kind: str, event_id: str = "evt_test00000001") -> GameEventEvent:
    return GameEventEvent(
        v=1,
        type="event",
        event="game_event",
        event_id=event_id,
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=GameEventData(player_uuid=UUID(PLAYER), player_name="Luciano", kind=kind, count=1),
    )


def _handler(bridge, clock, language="pt-BR"):
    ids = iter(f"act_{i:016x}" for i in range(100))
    return HandleGameEvent(
        ConversationStore(),
        clock,
        bridge=bridge,
        new_request_id=lambda: next(ids),
        language=lambda: language,
        pick=lambda: 0,
    )


def _spoken(bridge) -> list[str]:
    return [a.args.lines[0] for a in bridge.actions if a.action == "speak"]


def test_the_remark_follows_the_language_and_names_the_player():
    assert witness_remark("villager_killed", "Ana", "pt-BR", 0).startswith("Ana. Um aldeão")
    assert witness_remark("villager_killed", "Ana", "en", 0).startswith("Ana. A villager")


def test_a_kind_he_does_not_remark_on_has_no_line():
    assert witness_remark("blocks_broken", "Ana", "en", 0) is None


def test_he_speaks_when_he_sees_a_villager_die_once_per_cooldown():
    bridge = _Bridge()
    now = [0.0]
    handler = _handler(bridge, lambda: now[0])

    asyncio.run(handler(_event("villager_killed", "evt_test00000001")))
    now[0] = 10.0
    asyncio.run(handler(_event("villager_killed", "evt_test00000002")))
    assert len(_spoken(bridge)) == 1

    now[0] = 100.0
    asyncio.run(handler(_event("villager_killed", "evt_test00000003")))
    assert len(_spoken(bridge)) == 2


def test_no_mod_connected_is_swallowed():
    asyncio.run(_handler(_Bridge(fail=True), lambda: 0.0)(_event("villager_killed")))


def test_a_coup_draws_a_remark_in_the_world_language():
    assert witness_remark("took_scepter", "Luciano", "en", 0) is not None
    assert witness_remark("lost_scepter", "Luciano", "pt-BR", 1) is not None
