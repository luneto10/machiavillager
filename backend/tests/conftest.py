import socket

import pytest

LOCAL_HOSTS = {None, "localhost", "127.0.0.1", "::1", b"localhost", b"127.0.0.1", b"::1"}
PROXY_VARIABLES = ("HTTP_PROXY", "HTTPS_PROXY", "ALL_PROXY")


@pytest.fixture(autouse=True)
def no_network(monkeypatch):
    """Fails any test that reaches for another machine.

    A real request left running in the background outlives its event loop, and Python reports the
    half-made connection during whichever test runs next, so the failure looks random.
    """

    # A proxy would resolve the host for us and hide it from the check below.
    for name in PROXY_VARIABLES:
        monkeypatch.delenv(name, raising=False)
        monkeypatch.delenv(name.lower(), raising=False)

    reached = []
    resolve = socket.getaddrinfo

    def guarded(host, *args, **kwargs):
        if host in LOCAL_HOSTS:
            return resolve(host, *args, **kwargs)
        reached.append(host)
        raise OSError("tests must not use the network")

    monkeypatch.setattr(socket, "getaddrinfo", guarded)
    yield
    assert not reached, f"the test tried to reach {reached}"
