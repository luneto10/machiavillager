import pytest

from machiavillager.domain.npc_state import band_for_affinity


@pytest.mark.parametrize(
    ("value", "band"),
    [
        (0, "despised"),
        (19, "despised"),
        (20, "distrusted"),
        (39, "distrusted"),
        (40, "neutral"),
        (59, "neutral"),
        (60, "liked"),
        (79, "liked"),
        (80, "adored"),
        (100, "adored"),
    ],
)
def test_band_edges_match_the_affinity_words(value: int, band: str):
    # The edges sit at 19, 39, 59 and 79, the same as AFFINITY_BANDS, so each edge is checked.
    assert band_for_affinity(value) == band


@pytest.mark.parametrize("value", [-1, 101])
def test_value_outside_the_scale_is_refused(value: int):
    with pytest.raises(ValueError):
        band_for_affinity(value)
