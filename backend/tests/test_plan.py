"""The plan words, the posts and the visibility rule: pure functions, no I/O."""

from typing import get_args

import pytest

from machiavillager.domain.plan import (
    SCHEME_ROLES,
    SCHEME_WORDS,
    plan_facts,
    plan_visible,
    shown_scheme,
)
from machiavillager.domain.protocol.common import Scheme

SCHEMES = get_args(Scheme)


def test_every_scheme_has_its_words_and_its_post():
    assert set(SCHEME_WORDS) == set(SCHEMES)
    assert set(SCHEME_ROLES) == set(SCHEMES)


def test_each_scheme_words_are_one_plain_sentence():
    for words in SCHEME_WORDS.values():
        assert words.endswith(".")
        assert "\n" not in words


def test_the_posts_are_general_treasurer_and_prophet():
    assert SCHEME_ROLES == {
        "legion": "general",
        "emerald_bank": "treasurer",
        "the_order": "prophet",
    }


def test_the_fact_line_names_the_brand_and_how_it_is_built():
    assert plan_facts("the_order") == (
        "His plan: the Emerald Empire, built as an empire held by devotion, "
        "like a cult around him: "
        "he wants prophets and believers."
    )


@pytest.mark.parametrize("band", ["neutral", "liked", "adored"])
def test_plan_is_visible_to_the_bands_that_may_hear_it(band: str):
    assert plan_visible(band) is True


@pytest.mark.parametrize("band", ["despised", "distrusted"])
def test_plan_is_hidden_from_the_bands_that_hear_none_of_it(band: str):
    assert plan_visible(band) is False


def test_no_scheme_shows_no_plan():
    assert shown_scheme(None, 90, "ally") is None


def test_despised_and_dissident_hear_no_plan():
    assert shown_scheme("legion", 10, None) is None
    assert shown_scheme("legion", 90, "dissident") is None


def test_an_ally_hears_the_plan_whatever_the_affinity():
    assert shown_scheme("legion", 10, "ally") == "legion"


def test_an_undecided_player_hears_the_plan_by_affinity():
    assert shown_scheme("emerald_bank", 50, "undecided") == "emerald_bank"
    assert shown_scheme("emerald_bank", 30, "undecided") is None
