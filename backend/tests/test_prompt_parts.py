from typing import get_args

import pytest

from machiavillager.application.line_batch_prompt import KIND_RULES
from machiavillager.application.prompt_parts import (
    CHAT_BRAND_RULE,
    DISSIDENT_RULE,
    SECRECY_RULES,
    WORLD_RULE,
    brand_rule,
)
from machiavillager.domain.line_kinds import KIND_SPECS
from machiavillager.domain.protocol import LineKind
from machiavillager.domain.protocol.common import NpcBand


def test_the_shared_world_rule_text_is_pinned():
    assert WORLD_RULE == (
        "Never state anything about the current weather, the time of day or his surroundings: "
        "he cannot see them right now.\n"
    )


def test_the_secrecy_rules_text_is_pinned_for_every_band():
    assert SECRECY_RULES == {
        "despised": (
            "Secrecy: he reveals nothing about his plans, projects or what he has been doing. "
            "He says plainly, in his own words, that it is none of their business."
        ),
        "distrusted": (
            "Secrecy: he reveals nothing about his plans, projects or what he has been doing. "
            "He says plainly, in his own words, that he does not discuss it with them."
        ),
        "neutral": (
            "Secrecy: he stays vague. He may hint that something is going on, with no names, "
            "places or details."
        ),
        "liked": "Secrecy: he may hint at his plans in his own words, without the full details.",
        "adored": "Secrecy: he may share his plans openly, as he would with family.",
    }


def test_the_dissident_rule_text_is_pinned():
    assert DISSIDENT_RULE == (
        "This player turned down his proposal to join the plan. He did not refuse them, so he "
        "never says that he refused or decided against anything. He is cold, does not invite or "
        "insist, and may hint that he remembers the refusal."
    )


@pytest.mark.parametrize(
    ("language", "spelling"),
    [
        ("pt", "Império Esmeralda"),
        ("pt-BR", "Império Esmeralda"),
        ("en", "the Emerald Empire"),
        ("en-US", "the Emerald Empire"),
    ],
)
def test_the_brand_spelling_is_fixed_per_language(language, spelling):
    assert brand_rule(language) == (
        f'Whenever you name his empire, write it exactly as "{spelling}", the same every time.\n'
    )


def test_a_language_with_no_fixed_spelling_gets_no_brand_rule():
    assert brand_rule("de") == ""


def test_the_chat_brand_rule_gives_both_spellings_and_keeps_him_from_bringing_it_up():
    assert '"Império Esmeralda" in Portuguese' in CHAT_BRAND_RULE
    assert '"the Emerald Empire" in English' in CHAT_BRAND_RULE
    assert "Do not bring it up unprompted" in CHAT_BRAND_RULE


def test_every_band_has_a_secrecy_rule():
    assert set(SECRECY_RULES) == set(get_args(NpcBand))


def test_every_line_kind_has_a_spec_and_a_prompt_rule():
    kinds = set(get_args(LineKind))

    assert set(KIND_SPECS) == kinds
    assert set(KIND_RULES) == kinds
