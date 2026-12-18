"""The session must offer every note and story method the chat handlers call on it."""

import inspect

from machiavillager.application import ports
from machiavillager.application.world_session import WorldSession


def test_the_session_offers_every_method_of_the_memory_store():
    wanted = {
        name
        for name, member in vars(ports.MemoryStore).items()
        if inspect.isfunction(member) and not name.startswith("_")
    }

    assert wanted - {name for name in dir(WorldSession)} == set()
