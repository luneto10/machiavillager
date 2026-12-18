"""Item ids: the namespaced id the model sends, the words read back, and what a refusal says."""

import re

import pytest
from pydantic import ValidationError

from machiavillager.domain.debt_rules import item_id, item_words
from machiavillager.domain.protocol.actions import TrackDebtArgs
from machiavillager.domain.protocol.common import ITEM_ID_PATTERN
from machiavillager.infrastructure.memory_tools import refusal_text


@pytest.mark.parametrize(
    ("name", "expected"),
    [
        ("bread", "minecraft:bread"),
        ("  Iron_Ingot ", "minecraft:iron_ingot"),
        ("minecraft:cake", "minecraft:cake"),
        ("mymod:ruby", "mymod:ruby"),
    ],
)
def test_a_bare_name_becomes_a_minecraft_id(name: str, expected: str):
    assert item_id(name) == expected


@pytest.mark.parametrize(
    ("item", "words"),
    [
        ("minecraft:diamond_sword", "diamond sword"),
        ("minecraft:bread", "bread"),
        ("bread", "bread"),
    ],
)
def test_the_words_come_from_the_id(item: str, words: str):
    assert item_words(item) == words


@pytest.mark.parametrize("item", ["bread", "Minecraft:bread", "minecraft:", "sand block"])
def test_a_name_without_the_id_shape_is_not_an_item_id(item: str):
    assert re.fullmatch(ITEM_ID_PATTERN, item) is None


def test_the_protocol_refuses_a_bare_name_in_a_track_debt():
    with pytest.raises(ValidationError):
        TrackDebtArgs(goal_id=1, player_name="Luciano", item="bread", amount=1, days=1)


def test_a_refusal_for_the_phase_names_what_is_allowed_instead():
    text = refusal_text("item_not_in_phase")

    assert text.startswith("refused: that item is not allowed at this stage")
    assert "bread" in text and "iron_ingot" in text


def test_a_refusal_the_model_does_not_know_still_says_it_was_refused():
    assert refusal_text("timeout") == "refused: the game could not take the request"
