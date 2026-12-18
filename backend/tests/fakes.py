"""Test doubles shared by the backend tests: a fake mod, a clock, fake models and a test client."""

import json
from collections.abc import Iterator
from contextlib import contextmanager
from dataclasses import replace
from types import SimpleNamespace
from typing import Any

from fastapi.testclient import TestClient
from pydantic import SecretStr
from pydantic_ai.exceptions import ModelHTTPError
from pydantic_ai.messages import ModelMessage, ModelResponse, TextPart, ToolCallPart
from pydantic_ai.models.function import AgentInfo, FunctionModel

from machiavillager.api.app import create_app
from machiavillager.api.services import Services
from machiavillager.application.game_settings import GameSettings
from machiavillager.domain.protocol import PROTOCOL_VERSION, Succeeded
from machiavillager.infrastructure.settings import Settings, get_settings

TOKEN = "test-bridge-token-0123456789"
AUTH_HEADERS = {"Authorization": f"Bearer {TOKEN}"}
HELLO = '{"v": 1, "type": "hello", "mod_version": "0.1.0", "protocol": 1}'


class FakeBridge:
    """Stands in for the mod. Records each action; can raise as if no mod were connected."""

    def __init__(self, error: Exception | None = None, status: str | None = None) -> None:
        self._error = error
        self._status = status
        self.actions: list[Any] = []

    async def request(self, action: Any) -> Any:
        self.actions.append(action)
        if self._error is not None:
            raise self._error
        if self._status is not None:
            return SimpleNamespace(status=self._status)
        return Succeeded(
            v=PROTOCOL_VERSION,
            type="action_status",
            request_id=action.request_id,
            status="succeeded",
        )


def make_services(**fields: Any) -> Services:
    """Services with a fake bridge and no chat model, except the fields a test sets itself."""

    return Services(
        **(
            {
                "game_bridge": FakeBridge(),
                "llm_writer": None,
                "game_settings": GameSettings("en", "mild"),
            }
            | fields
        )
    )


class FakeClock:
    """A clock the test moves by hand, in seconds."""

    def __init__(self, now: float = 1000.0) -> None:
        self.now = now

    def __call__(self) -> float:
        return self.now


def tool_reply(tool_name: str, args: dict[str, Any], model_name: str = "fake-ok") -> ModelResponse:
    """A model reply that calls one tool with these arguments."""

    return ModelResponse(
        parts=[ToolCallPart(tool_name=tool_name, args=args)],
        model_name=model_name,
    )


def function_model(reply: ModelResponse | Exception, model_name: str = "fake-ok") -> FunctionModel:
    """A fake model that always gives this reply, or raises this error."""

    def respond(messages: list[ModelMessage], info: AgentInfo) -> ModelResponse:
        if isinstance(reply, Exception):
            raise reply
        return reply

    return FunctionModel(respond, model_name=model_name)


def rate_limited_model(model_name: str = "fake-429") -> FunctionModel:
    """A fake model whose provider answers HTTP 429, like a rate limit."""

    error = ModelHTTPError(status_code=429, model_name=model_name, body={"error": "rate"})
    return function_model(error, model_name)


def plain_text_model(model_name: str = "fake-text") -> FunctionModel:
    """A fake model that answers in plain text, so no tool is ever called."""

    reply = ModelResponse(parts=[TextPart(content="no tool call here")], model_name=model_name)
    return function_model(reply, model_name)


def make_client(**fields: Any) -> TestClient:
    """A test client over a fresh app; the bridge token is TOKEN unless a test sets another."""

    # _env_file=None keeps a developer's real .env out of the tests.
    settings = Settings(_env_file=None, **({"bridge_token": SecretStr(TOKEN)} | fields))
    app = create_app(settings)
    app.dependency_overrides[get_settings] = lambda: settings
    # No world file in ordinary tests, so a hello does not write into backend/data.
    app.state.services = replace(app.state.services, on_world=lambda world: None)
    return TestClient(app)


@contextmanager
def connect_fake_mod(client: TestClient) -> Iterator[Any]:
    """Open the bridge socket as the mod: send hello, read the welcome, then yield the socket."""

    with client.websocket_connect("/bridge", headers=AUTH_HEADERS) as mod:
        mod.send_text(HELLO)
        mod.receive_text()  # welcome
        yield mod


def status_json(request_id: str, status: str, **extra: Any) -> str:
    """An action_status message the mod sends back for one request."""

    body = {"v": PROTOCOL_VERSION, "type": "action_status", "request_id": request_id}
    return json.dumps(body | {"status": status} | extra)
