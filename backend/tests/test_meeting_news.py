import random

from machiavillager.application.meeting_news import NEWS_COUNT, NEWS_RULES, news_facts

CHRONICLE = [
    (3, "Ana took the Scepter from him; Bob died."),
    (4, "Cy killed a villager in front of him."),
    (5, "Dee paid off 12 bread."),
]


def test_an_empty_chronicle_brings_no_news():
    assert news_facts([]) == []


def test_at_most_two_real_events_come_with_their_day():
    facts = news_facts(CHRONICLE, random.Random(1))

    assert any(rule in facts[0] for rule in NEWS_RULES.values())
    events = facts[1:]
    assert len(events) == NEWS_COUNT
    real = {f"- day {day}: {event}" for day, text in CHRONICLE for event in text.split("; ")}
    assert set(events) <= real


def test_a_day_with_two_events_is_split_so_one_can_come_alone():
    seen = {tuple(news_facts(CHRONICLE, random.Random(seed))[1:]) for seed in range(40)}

    assert any("Bob died." in line for picked in seen for line in picked)
    assert len(seen) > 1


def test_one_event_gives_one_line():
    assert len(news_facts([(1, "Ana died.")], random.Random(0))) == 2


def test_some_talks_must_carry_news_and_some_may():
    headers = {news_facts(CHRONICLE, random.Random(seed))[0] for seed in range(40)}

    assert any(NEWS_RULES[True] in header for header in headers)
    assert any(NEWS_RULES[False] in header for header in headers)
