import pytest

from machiavillager.domain.perception_gate import offered_kinds
from machiavillager.domain.places import mask_places


@pytest.mark.parametrize(
    "text",
    [
        "oi, tudo bem?",
        "voce e muito engracado",
        "bom dia luneto",
        "kkkk verdade",
        "que dia lindo?",
    ],
)
def test_plain_chat_offers_no_tool(text):
    assert offered_kinds(text) == ()


@pytest.mark.parametrize(
    ("text", "expected"),
    [
        ("me fala do clima dessa regiao", ("nearby", "world")),
        ("me fala como ta essa regiao aqui", ("nearby", "world")),
        ("what is around me", ("nearby", "world")),
        ("to segurando uma espada", ("player",)),
        ("receita de tocha", ("recipe",)),
        ("onde fica a fortaleza?", ("village", "structure", "ore", "nearby")),
        ("quem esta perto de mim", ("village", "structure", "ore", "nearby")),
        ("que horas sao", ("world",)),
        ("tem minerio de ferro por aqui", ("village", "structure", "ore")),
    ],
)
def test_intent_words_offer_their_kinds_in_fixed_order(text, expected):
    assert offered_kinds(text) == expected


def test_mask_places_numbering_continues_across_calls():
    first, places = mask_places(["nearest village at x=-1569 z=-334"])
    second, places = mask_places(["fortress at x=12 z=-7"], places)

    assert first == ["nearest village at {place1}"]
    assert second == ["fortress at {place2}"]
    assert places == {"{place1}": "-1569, -334", "{place2}": "12, -7"}
