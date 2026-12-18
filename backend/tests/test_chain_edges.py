import asyncio
import logging
from typing import get_args

from machiavillager.api.bridge.events import _ROUTES
from machiavillager.domain.protocol import ModEvent
from machiavillager.infrastructure.llm_batch_writer import LlmBatchWriter


def test_every_background_event_type_has_a_route():
    # Why: an event in the ModEvent union with no route would raise KeyError in the socket loop.
    union = get_args(get_args(ModEvent)[0])
    background = {
        event
        for event in union
        if event.__name__ not in ("DevModelEvent", "SettingsChangedEvent", "MemoryWipedEvent")
    }

    assert set(_ROUTES) == background


def test_a_writer_with_no_models_returns_nothing_without_an_error(caplog):
    # Why: an empty chain must give [] quietly, not a ValueError from an empty ExceptionGroup.
    writer = LlmBatchWriter(
        [],
        timeout_seconds=20.0,
        max_tokens=1500,
        language=lambda: "en",
        profanity=lambda: "mild",
        batch_size=15,
        band_batch_size=8,
        read_persona=lambda: "Persona.",
    )

    with caplog.at_level(logging.WARNING):
        lines = asyncio.run(writer.write_batch("bark", "partner", "calm"))

    assert lines == []
    assert "ValueError" not in caplog.text
