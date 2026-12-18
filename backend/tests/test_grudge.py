import pytest

from machiavillager.domain.grudge import (
    APOLOGY_GAP_SECONDS,
    IRRITATION_WINDOW_SECONDS,
    SULK_AT,
    SULK_AT_ADORED,
    SULK_SECONDS,
    Grudge,
    react,
)


def _run_lines(lines, *, sulk_at=SULK_AT):
    """Feed (now, rude, apology) lines in order; return every reaction and the final grudge."""

    grudge = Grudge()
    reactions = []
    for now, rude, apology in lines:
        grudge, reaction = react(grudge, rude=rude, apology=apology, now=now, sulk_at=sulk_at)
        reactions.append(reaction)
    return reactions, grudge


def _insults(*times):
    return [(now, True, False) for now in times]


def _four_insults_then(*lines):
    """Sulk at t=3 (four quick insults), then the given lines."""

    return [*_insults(0, 1, 2, 3), *lines]


def test_one_insult_gets_no_hint():
    reactions, grudge = _run_lines(_insults(0))

    assert reactions == ["normal"]
    assert grudge.sulking_since is None


def test_second_insult_tells_him_to_cut_it_out():
    reactions, _ = _run_lines(_insults(0, 1))

    assert reactions == ["normal", "stop_it"]


def test_third_insult_gets_a_cold_one_line_answer():
    reactions, _ = _run_lines(_insults(0, 1, 2))

    assert reactions == ["normal", "stop_it", "cold"]


def test_fourth_insult_starts_the_sulk_but_he_still_answers():
    reactions, grudge = _run_lines(_insults(0, 1, 2, 3))

    assert reactions == ["normal", "stop_it", "cold", "last_word"]
    assert grudge.sulking_since == 3


def test_insults_older_than_the_window_drop_out():
    # The line at 700 is 700 s after the first, and 600 s after the second: both are out.
    reactions, grudge = _run_lines(_insults(0, 100, 700))

    assert reactions == ["normal", "stop_it", "normal"]
    assert grudge.rude_times == (700,)


def test_an_insult_just_inside_the_window_still_counts():
    reactions, _ = _run_lines(_insults(0, 100, 200, IRRITATION_WINDOW_SECONDS - 1))

    assert reactions[-1] == "last_word"


def test_an_insult_exactly_at_the_window_edge_no_longer_counts():
    reactions, _ = _run_lines(_insults(0, 100, 200, IRRITATION_WINDOW_SECONDS))

    assert reactions[-1] == "cold"


def test_adored_player_needs_six_insults_and_keeps_the_hints_at_two_and_three():
    reactions, grudge = _run_lines(_insults(0, 1, 2, 3, 4, 5), sulk_at=SULK_AT_ADORED)

    assert reactions == ["normal", "stop_it", "cold", "normal", "normal", "last_word"]
    assert grudge.sulking_since == 5


def test_adored_player_with_four_insults_is_not_sulking():
    _, grudge = _run_lines(_insults(0, 1, 2, 3), sulk_at=SULK_AT_ADORED)

    assert grudge.sulking_since is None


def test_a_rude_line_while_sulking_is_silent_and_keeps_the_sulk():
    reactions, grudge = _run_lines(_four_insults_then((4, True, False)))

    assert reactions[-1] == "silent"
    assert grudge.sulking_since == 3


def test_a_kind_line_that_is_not_an_apology_is_silent_while_sulking():
    reactions, grudge = _run_lines(_four_insults_then((10, False, False)))

    assert reactions[-1] == "silent"
    assert grudge.apologies == 0


def test_first_apology_is_silent_and_counted():
    reactions, grudge = _run_lines(_four_insults_then((10, False, True)))

    assert reactions[-1] == "silent"
    assert grudge.apologies == 1
    assert grudge.last_apology_at == 10
    assert grudge.sulking_since == 3


def test_second_apology_too_soon_is_silent_and_not_counted():
    reactions, grudge = _run_lines(
        _four_insults_then((10, False, True), (10 + APOLOGY_GAP_SECONDS - 1, False, True))
    )

    assert reactions[-2:] == ["silent", "silent"]
    assert grudge.apologies == 1
    assert grudge.last_apology_at == 10


def test_second_apology_spaced_out_forgives_and_resets_everything():
    reactions, grudge = _run_lines(_four_insults_then((10, False, True), (30, False, True)))

    assert reactions[-1] == "forgive"
    assert grudge == Grudge()


def test_apology_exactly_at_the_gap_counts_toward_forgiveness():
    reactions, _ = _run_lines(
        _four_insults_then((10, False, True), (10 + APOLOGY_GAP_SECONDS, False, True))
    )

    assert reactions[-1] == "forgive"


def test_a_rude_apology_while_sulking_is_a_rude_line_and_not_counted():
    reactions, grudge = _run_lines(_four_insults_then((10, True, True)))

    assert reactions[-1] == "silent"
    assert grudge.apologies == 0
    assert grudge.last_apology_at is None


def test_the_sulk_ends_by_itself_after_sulk_seconds_without_a_rude_line():
    # Sulk starts at 3 (the last rude line). At 602 it still holds; at 603 the sulk has ended.
    still_sulking, _ = _run_lines(_four_insults_then((3 + SULK_SECONDS - 1, False, False)))
    ended, grudge = _run_lines(_four_insults_then((3 + SULK_SECONDS, False, False)))

    assert still_sulking[-1] == "silent"
    assert ended[-1] == "normal"
    assert grudge.sulking_since is None


def test_a_line_after_the_sulk_ended_is_answered_with_no_hint_even_if_rude():
    reactions, grudge = _run_lines(_four_insults_then((3 + SULK_SECONDS, True, False)))

    assert reactions[-1] == "normal"
    assert grudge.rude_times == (3 + SULK_SECONDS,)


def test_a_rude_line_while_sulking_refreshes_the_clock_for_the_auto_end():
    # The rude line at 500 restarts the 600 s clock, so at 1000 (500 s later) he is still sulking.
    reactions, grudge = _run_lines(_four_insults_then((500, True, False), (1000, False, False)))

    assert reactions[-2:] == ["silent", "silent"]
    assert grudge.sulking_since == 3
    assert grudge.last_rude_at == 500


def test_react_does_not_change_the_grudge_it_was_given():
    before = Grudge()

    react(before, rude=True, apology=False, now=0, sulk_at=SULK_AT)

    assert before == Grudge()


@pytest.mark.parametrize("rude, apology", [(False, False), (True, True)])
def test_a_sulking_player_gets_silence_unless_the_apology_counts(rude, apology):
    reactions, _ = _run_lines(_four_insults_then((10, rude, apology)))

    assert reactions[-1] == "silent"
