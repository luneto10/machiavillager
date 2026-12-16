from concurrent.futures import ThreadPoolExecutor
from typing import Any

from fakes import connect_fake_mod, make_client, status_json
from fastapi.testclient import TestClient

from machiavillager.domain.protocol import PROTOCOL_VERSION, SpeakAction, parse_message

SPEAK_TIMEOUT_MS = 5000
# Generous for a CI box, still short enough that a hang fails instead of stalling forever.
POST_WAIT_SECONDS = 10


def _post_speak(client: TestClient, lines: list[str]) -> Any:
    return client.post("/dev/speak", json={"lines": lines, "timeout_ms": SPEAK_TIMEOUT_MS})


def test_endpoint_is_absent_when_dev_endpoints_are_off():
    response = make_client(dev_endpoints=False).post("/dev/speak", json={"lines": ["Hi"]})

    assert response.status_code == 404


def test_speak_without_a_connected_mod_answers_503():
    response = make_client(dev_endpoints=True).post("/dev/speak", json={"lines": ["Hi"]})

    assert response.status_code == 503
    assert "no mod is connected" in response.json()["detail"]


def test_empty_lines_are_rejected_before_reaching_the_bridge():
    response = make_client(dev_endpoints=True).post("/dev/speak", json={"lines": []})

    assert response.status_code == 422


def test_speak_returns_succeeded_when_the_mod_reports_success():
    with (
        make_client(dev_endpoints=True) as client,
        connect_fake_mod(client) as mod,
        ThreadPoolExecutor(max_workers=1) as pool,
    ):
        post = pool.submit(_post_speak, client, ["Hello there."])
        action = parse_message(mod.receive_text())
        assert isinstance(action, SpeakAction)

        # Progress first: the backend must keep waiting until the terminal status.
        for status in ("accepted", "running", "succeeded"):
            mod.send_text(status_json(action.request_id, status))
        response = post.result(timeout=POST_WAIT_SECONDS)

    assert response.status_code == 200
    assert response.json() == {
        "v": PROTOCOL_VERSION,
        "type": "action_status",
        "request_id": action.request_id,
        "status": "succeeded",
    }


def test_speak_returns_rejected_with_the_mods_reason():
    with (
        make_client(dev_endpoints=True) as client,
        connect_fake_mod(client) as mod,
        ThreadPoolExecutor(max_workers=1) as pool,
    ):
        post = pool.submit(_post_speak, client, ["Hello there."])
        action = parse_message(mod.receive_text())
        mod.send_text(status_json(action.request_id, "rejected", reason="cooldown"))
        response = post.result(timeout=POST_WAIT_SECONDS)

    assert response.status_code == 200
    assert response.json()["status"] == "rejected"
    assert response.json()["reason"] == "cooldown"


def test_mod_disconnect_fails_the_pending_request():
    with make_client(dev_endpoints=True) as client, ThreadPoolExecutor(max_workers=1) as pool:
        with connect_fake_mod(client) as mod:
            post = pool.submit(_post_speak, client, ["Hello there."])
            parse_message(mod.receive_text())
            # Leaving the with-block closes the mod socket while the request is pending.
        response = post.result(timeout=POST_WAIT_SECONDS)

    assert response.status_code == 200
    assert response.json()["status"] == "failed"
    assert response.json()["reason"] == "disconnected"
