from machiavillager.domain.places import fill_places, mask_places


def test_a_village_and_an_ore_become_tokens_and_distances_stay():
    facts = [
        "nearest village at x=-1569 z=-334, about 212 blocks NE",
        "nearest diamond ore at 120 12 -34, about 9 blocks SE",
    ]

    masked, places = mask_places(facts)

    assert masked == [
        "nearest village at {place1}, about 212 blocks NE",
        "nearest diamond ore at {place2}, about 9 blocks SE",
    ]
    assert places == {"{place1}": "-1569, -334", "{place2}": "120, 12, -34"}


def test_the_numbers_come_back_where_the_model_wrote_the_token():
    _, places = mask_places(["village at x=5 z=-7, about 3 blocks N"])

    assert fill_places(["fica em {place1}, bem perto"], places) == ["fica em 5, -7, bem perto"]


def test_a_token_the_model_invented_is_dropped():
    assert fill_places(["olha {place9} la", "{place3}"], {}) == ["olha  la"]


def test_facts_without_a_place_pass_unchanged():
    assert mask_places(["no village within 256 blocks"]) == (["no village within 256 blocks"], {})
