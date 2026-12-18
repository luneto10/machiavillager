"""The small-talk topics: distinct, short, never gory, and picked so the recent ones are skipped."""

from machiavillager.domain.on_his_mind import NO_REPEAT_WINDOW, TOPICS, pick_topic

TOP_ROLL = 0.999999


def test_there_are_thirty_distinct_topics():
    assert len(TOPICS) == 30
    assert len(set(TOPICS)) == 30


def test_each_topic_is_one_line_under_110_characters():
    for topic in TOPICS:
        assert len(topic) < 110
        assert "\n" not in topic


def test_no_topic_is_gory_or_about_killing_or_blood():
    for topic in TOPICS:
        lowered = topic.lower()
        assert "kill" not in lowered
        assert "blood" not in lowered
        assert "gore" not in lowered


def test_pick_topic_with_roll_zero_takes_the_first_topic():
    assert pick_topic([], 0.0) == TOPICS[0]


def test_pick_topic_with_the_top_roll_takes_the_last_topic():
    assert pick_topic([], TOP_ROLL) == TOPICS[-1]


def test_pick_topic_skips_the_recent_ones():
    recent = TOPICS[:NO_REPEAT_WINDOW]

    assert pick_topic(recent, 0.0) == TOPICS[NO_REPEAT_WINDOW]
    assert pick_topic(recent, TOP_ROLL) == TOPICS[-1]


def test_pick_topic_falls_back_to_all_topics_when_every_one_is_recent():
    assert pick_topic(TOPICS, 0.0) == TOPICS[0]
    assert pick_topic(TOPICS, TOP_ROLL) == TOPICS[-1]
