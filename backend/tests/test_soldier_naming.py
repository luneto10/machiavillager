import asyncio
from datetime import UTC, datetime
from uuid import UUID

from machiavillager.application.ports import BridgeUnavailable
from machiavillager.application.soldier_name_prompt import clean_soldier_name
from machiavillager.application.soldier_naming import HandleSoldierRecruited
from machiavillager.domain.protocol import SoldierRecruitedData, SoldierRecruitedEvent

SOLDIER = UUID("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69")


class _Namer:
    has_models = True

    def __init__(self, names: list[str | None]) -> None:
        self._names = iter(names)
        self.prompts: list[str] = []

    async def write_name(self, messages):
        self.prompts.append(messages[0].content)
        return next(self._names)


class _Bridge:
    def __init__(self, fail: bool = False) -> None:
        self.actions: list = []
        self._fail = fail

    async def request(self, action):
        if self._fail:
            raise BridgeUnavailable
        self.actions.append(action)


def _event() -> SoldierRecruitedEvent:
    return SoldierRecruitedEvent(
        v=1,
        type="event",
        event_id="evt_test00000009",
        event="soldier_recruited",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=SoldierRecruitedData(soldier_uuid=SOLDIER, rank="officer"),
    )


def _handler(namer, bridge) -> HandleSoldierRecruited:
    ids = iter(f"act_{i:016x}" for i in range(100))
    return HandleSoldierRecruited(namer, bridge, lambda: next(ids), language=lambda: "pt-BR")


def test_a_new_soldier_gets_the_name_the_model_wrote():
    bridge = _Bridge()

    asyncio.run(_handler(_Namer(["  Brutus Cornbreaker "]), bridge)(_event()))

    [action] = bridge.actions
    assert action.action == "name_soldier"
    assert action.args.soldier_uuid == SOLDIER
    assert action.args.name == "Brutus Cornbreaker"


def test_names_already_given_are_sent_back_so_two_soldiers_do_not_share_one():
    namer = _Namer(["Brutus", "Cato"])
    handler = _handler(namer, _Bridge())

    asyncio.run(handler(_event()))
    asyncio.run(handler(_event()))

    assert "none yet" in namer.prompts[0]
    assert "Brutus" in namer.prompts[1]


def test_no_name_from_the_model_sends_nothing():
    bridge = _Bridge()

    asyncio.run(_handler(_Namer([None]), bridge)(_event()))

    assert bridge.actions == []


def test_no_mod_connected_is_swallowed():
    asyncio.run(_handler(_Namer(["Brutus"]), _Bridge(fail=True))(_event()))


def test_a_name_is_trimmed_unquoted_and_cut_to_the_limit():
    assert clean_soldier_name('"Cato"') == "Cato"
    assert clean_soldier_name("   ") is None
    assert len(clean_soldier_name("x" * 100)) <= 24
