from typing import get_args

from machiavillager.application.line_batch_prompt import KIND_RULES
from machiavillager.application.prompt_parts import SECRECY_RULES, WORLD_RULE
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


def test_every_band_has_a_secrecy_rule():
    assert set(SECRECY_RULES) == set(get_args(NpcBand))


def test_every_line_kind_has_a_spec_and_a_prompt_rule():
    kinds = set(get_args(LineKind))

    assert set(KIND_SPECS) == kinds
    assert set(KIND_RULES) == kinds
