import asyncio
from typing import Any

import pytest

import machiavillager.application.gather_facts as gather_module
from machiavillager.application.gather_facts import gather_facts
from machiavillager.application.ports import BridgeUnavailable
from machiavillager.domain.perception import Need
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    Failed,
    QueryAction,
    Succeeded,
)

REQUEST_ID = "act_0123456789abcdef"
NEEDS = (Need("village"), Need("ore", "diamond"))


def _succeeded(facts: list[str] | None = None) -> Succeeded:
    # facts is left out, not passed as None: the contract refuses an explicit null.
    extra = {} if facts is None else {"facts": facts}
    return Succeeded(
        v=PROTOCOL_VERSION,
        type="action_status",
        request_id=REQUEST_ID,
        status="succeeded",
        **extra,
    )


def _failed() -> Failed:
    return Failed(
        v=PROTOCOL_VERSION,
        type="action_status",
        request_id=REQUEST_ID,
        status="failed",
        reason="query broke",
    )


class FakeBridge:
    """Records each action and answers with one status, or raises one error."""

    def __init__(self, status: Any = None, error: Exception | None = None) -> None:
        self._status = status
        self._error = error
        self.actions: list[Any] = []

    async def request(self, action: Any) -> Any:
        self.actions.append(action)
        if self._error is not None:
            raise self._error
        return self._status


class HangingBridge(FakeBridge):
    """A mod that never answers: only the wait in gather_facts can end the call."""

    async def request(self, action: Any) -> Any:
        self.actions.append(action)
        await asyncio.Event().wait()


def _gather(bridge: FakeBridge) -> list[str]:
    return asyncio.run(gather_facts(bridge, NEEDS, REQUEST_ID))


def test_succeeded_facts_are_returned():
    bridge = FakeBridge(_succeeded(["nearest village at x=-1569 z=-334, about 212 blocks NE"]))

    assert _gather(bridge) == ["nearest village at x=-1569 z=-334, about 212 blocks NE"]


def test_succeeded_without_facts_gives_nothing():
    assert _gather(FakeBridge(_succeeded(None))) == []


def test_failed_status_gives_nothing():
    assert _gather(FakeBridge(_failed())) == []


def test_no_connected_mod_gives_nothing_and_does_not_raise():
    assert _gather(FakeBridge(error=BridgeUnavailable("no mod"))) == []


def test_a_mod_that_never_answers_gives_nothing_after_the_wait(monkeypatch):
    monkeypatch.setattr(gather_module, "QUERY_WAIT_SECONDS", 0.01)

    assert _gather(HangingBridge()) == []


def test_the_query_asks_each_need_with_the_mod_timeout():
    bridge = FakeBridge(_succeeded(["a fact"]))

    _gather(bridge)

    action = bridge.actions[0]
    assert isinstance(action, QueryAction)
    assert action.action == "query"
    assert action.timeout_ms == 1500
    assert [(item.kind, item.arg) for item in action.args.queries] == [
        ("village", None),
        ("ore", "diamond"),
    ]


def test_an_absent_arg_is_left_out_of_the_wire_json():
    bridge = FakeBridge(_succeeded(["a fact"]))

    _gather(bridge)

    wire = bridge.actions[0].model_dump_json(exclude_none=True)
    assert '"arg":null' not in wire
    assert '{"kind":"village"}' in wire


@pytest.mark.parametrize("status", [_succeeded(None), _failed()])
def test_every_non_facts_answer_asks_the_mod_only_once(status):
    bridge = FakeBridge(status)

    _gather(bridge)

    assert len(bridge.actions) == 1
