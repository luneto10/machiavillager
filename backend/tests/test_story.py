"""The story he keeps: what he calls a player, the moments he never forgets, and the chronicle of
the game days. Covers the rules, the store and its upgrade, the tools, the prompt blocks and the
events that write the chronicle."""

import asyncio
import contextlib
import sqlite3
from datetime import UTC, datetime
from pathlib import Path
from uuid import UUID

from fakes import FakeClock
from prompt_recall import with_recall
from pydantic_ai import Agent
from test_memory_tools import PLAYER, _calls_then_answers

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.handle_game_event import HandleGameEvent
from machiavillager.application.meeting_prompt import build_meeting_prompt
from machiavillager.application.ports import Epithet
from machiavillager.application.prompt_builder import (
    CHRONICLE_HEADER,
    MOMENTS_HEADER,
    NEW_PLAYER_LINE,
    STORY_RULE,
    build_prompt,
)
from machiavillager.domain.debt_rules import item_words
from machiavillager.domain.protocol import PROTOCOL_VERSION, GameEventData, GameEventEvent
from machiavillager.domain.protocol.meeting import MeetingNeededData
from machiavillager.domain.story import (
    CHRONICLE_DAY_LENGTH,
    CHRONICLE_PROMPT_CHARS,
    MAX_MOMENTS,
    chronicle_with,
    epithet_fits,
)
from machiavillager.infrastructure.memory_tools import NOT_SPEAKER, memory_toolset
from machiavillager.infrastructure.world_memory import (
    EPITHET_WORDS,
    FORGOTTEN,
    MIGRATIONS,
    MOMENT_TOO_LONG,
    MOMENTS_FULL,
    NO_SUCH_MOMENT,
    WorldDatabase,
    open_world,
)

NAME = "Luciano"
KEY = f"player:{PLAYER}"


def _db(tmp_path: Path) -> WorldDatabase:
    return WorldDatabase(tmp_path / "story.sqlite")


def _briefing_for(gossip_about: str | None = None) -> MeetingNeededData:
    fields = {
        "meeting_id": "meet_01",
        "player_name": NAME,
        "phase": "seeds",
        "mood": "calm",
        "affinity": 50,
        "independence": 20,
        "stance": "undecided",
        "topics": ["opening", "gossip", "closing"] if gossip_about else ["opening", "closing"],
    }
    if gossip_about is not None:
        fields["gossip_about"] = gossip_about
    return MeetingNeededData(**fields)


def _prompt(**kwargs) -> str:
    messages = build_prompt("Persona text.", NAME, [], None, **with_recall(kwargs))
    return "\n".join(message.content for message in messages if message.role == "system")


def _game_event(kind: str, **fields) -> GameEventEvent:
    return GameEventEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id="evt_story0000001",
        event="game_event",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=GameEventData(player_uuid=UUID(PLAYER), player_name=NAME, kind=kind, **fields),
    )


class DatedWorld:
    """A world database that also knows the game day the mod last reported."""

    def __init__(self, db: WorldDatabase, day: int | None) -> None:
        self._db = db
        self._day = day

    def last_day(self) -> int | None:
        return self._day

    def __getattr__(self, name: str):
        return getattr(self._db, name)


def test_an_epithet_has_two_to_five_words():
    assert not epithet_fits("Bread")
    assert epithet_fits("the Bread Thief")
    assert epithet_fits("a b c d e")
    assert not epithet_fits("the Bread Thief of the Village Square")


def test_a_chronicle_day_joins_lines_and_refuses_one_past_its_length():
    assert chronicle_with(None, "A.") == "A."
    assert chronicle_with("A.", "B.") == "A.; B."
    assert chronicle_with("x" * (CHRONICLE_DAY_LENGTH - 5), "y" * 20) is None


def test_the_epithet_keeps_the_name_it_replaced(tmp_path: Path):
    with contextlib.closing(_db(tmp_path)) as db:
        db.set_epithet(NAME, "the Debtor", 2)
        assert db.set_epithet(NAME, "the Bread Thief", 3) == "epithet set"

        assert db.epithet(NAME) == Epithet("the Bread Thief", "the Debtor")


def test_an_epithet_outside_two_to_five_words_is_refused(tmp_path: Path):
    with contextlib.closing(_db(tmp_path)) as db:
        assert db.set_epithet(NAME, "Bread", 1) == EPITHET_WORDS
        assert db.epithet(NAME) is None


def test_moments_are_capped_and_the_weakest_is_forgotten(tmp_path: Path):
    with contextlib.closing(_db(tmp_path)) as db:
        for index in range(MAX_MOMENTS):
            assert db.mark_moment(NAME, f"moment {index}", 1).startswith("moment kept")

        assert db.mark_moment(NAME, "one more", 1) == MOMENTS_FULL
        weakest = db.moments(NAME)[0].id
        assert db.forget_moment(NAME, weakest) == FORGOTTEN
        assert db.mark_moment(NAME, "one more", 1).startswith("moment kept")


def test_a_moment_longer_than_160_characters_is_refused(tmp_path: Path):
    with contextlib.closing(_db(tmp_path)) as db:
        assert db.mark_moment(NAME, "x" * 161, 1) == MOMENT_TOO_LONG
        assert db.moments(NAME) == []


def test_a_moment_is_forgotten_only_for_the_player_it_is_about(tmp_path: Path):
    with contextlib.closing(_db(tmp_path)) as db:
        db.mark_moment(NAME, "killed you with a shovel", 3)
        moment_id = db.moments(NAME)[0].id

        assert db.forget_moment("Ana", moment_id) == NO_SUCH_MOMENT
        assert len(db.moments(NAME)) == 1


def test_the_chronicle_joins_a_day_and_reads_the_newest_days_oldest_first(tmp_path: Path):
    with contextlib.closing(_db(tmp_path)) as db:
        db.append_chronicle(1, "A.")
        db.append_chronicle(1, "B.")
        db.append_chronicle(2, "C.")

        assert db.chronicle_recent(12) == [(1, "A.; B."), (2, "C.")]
        assert db.chronicle_recent(1) == [(2, "C.")]


def test_a_chronicle_line_past_the_day_length_is_left_out(tmp_path: Path):
    with contextlib.closing(_db(tmp_path)) as db:
        db.append_chronicle(1, "x" * (CHRONICLE_DAY_LENGTH - 2))
        db.append_chronicle(1, "one more line")

        assert db.chronicle_recent(12) == [(1, "x" * (CHRONICLE_DAY_LENGTH - 2))]


def test_a_conversation_has_lines_only_once_one_is_stored(tmp_path: Path):
    from machiavillager.application.prompt_builder import ConversationLine

    with contextlib.closing(_db(tmp_path)) as db:
        assert db.has_lines(KEY) is False
        db.append(KEY, ConversationLine(NAME, "hi", from_npc=False))
        assert db.has_lines(KEY) is True


def test_a_wipe_empties_the_story_too(tmp_path: Path):
    with contextlib.closing(_db(tmp_path)) as db:
        db.set_epithet(NAME, "the Bread Thief", 1)
        db.mark_moment(NAME, "killed you", 1)
        db.append_chronicle(1, "Luciano died.")

        db.wipe()

        assert db.epithet(NAME) is None
        assert db.moments(NAME) == []
        assert db.chronicle_recent(12) == []


def test_a_version_seven_file_is_upgraded_to_the_story_tables(tmp_path: Path):
    path = tmp_path / "old.sqlite"
    with contextlib.closing(sqlite3.connect(path)) as connection:
        connection.executescript("".join(MIGRATIONS[:7]) + "PRAGMA user_version = 7;")
        connection.execute(
            "INSERT INTO goals (id, text, status, player, updated_at)"
            " VALUES (1, 'get the bakery rebuilt', 'active', NULL, 0)"
        )
        connection.commit()

    with contextlib.closing(WorldDatabase(path)) as upgraded:
        version = upgraded._connection.execute("PRAGMA user_version").fetchone()[0]
        assert version == len(MIGRATIONS)
        assert [goal.id for goal in upgraded.active_goals()] == [1]
        upgraded.set_epithet(NAME, "the Bread Thief", 1)
        upgraded.mark_moment(NAME, "killed you", 1)
        upgraded.append_chronicle(1, "Luciano died.")
        assert upgraded.epithet(NAME) == Epithet("the Bread Thief", None)
        assert len(upgraded.moments(NAME)) == 1
        assert upgraded.chronicle_recent(12) == [(1, "Luciano died.")]


def test_the_epithet_tools_name_only_the_player_talked_to(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        agent = Agent(
            _calls_then_answers("set_epithet", {"player": "Ana", "epithet": "the Bread Thief"}),
            toolsets=[memory_toolset(db, PLAYER, False, name=NAME, day=3)],
        )

        assert asyncio.run(agent.run("hi")).output == NOT_SPEAKER
        assert db.epithet("Ana") is None


def test_the_epithet_tool_names_the_speaker_and_dates_it(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        agent = Agent(
            _calls_then_answers("set_epithet", {"player": NAME, "epithet": "the Bread Thief"}),
            toolsets=[memory_toolset(db, PLAYER, False, name=NAME, day=3)],
        )

        assert asyncio.run(agent.run("hi")).output == "epithet set"
        assert db.epithet(NAME) == Epithet("the Bread Thief", None)


def test_the_moment_tool_dates_the_moment_from_the_mod_day(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        agent = Agent(
            _calls_then_answers(
                "mark_moment", {"player": NAME, "text": "killed you with a shovel"}
            ),
            toolsets=[memory_toolset(db, PLAYER, False, name=NAME, day=3)],
        )

        asyncio.run(agent.run("hi"))

        assert [(moment.day, moment.text) for moment in db.moments(NAME)] == [
            (3, "killed you with a shovel")
        ]


def test_the_epithet_line_names_the_speaker_and_the_name_before():
    text = _prompt(epithet=("the Bread Thief", "the Debtor"))

    assert "You call Luciano 'the Bread Thief' (before: 'the Debtor')." in text


def test_the_epithet_line_has_no_before_when_nothing_was_named_before():
    text = _prompt(epithet=("the Bread Thief", None))

    assert "You call Luciano 'the Bread Thief'." in text
    assert "before:" not in text


def test_moments_are_listed_with_their_day_and_id():
    text = _prompt(moments=[(4, 3, "killed you with a shovel.")])

    assert (
        f"{MOMENTS_HEADER.format(speaker=NAME)}\n- day 3: killed you with a shovel. (id 4)" in text
    )


def test_the_story_tools_rule_comes_with_the_memory_tools():
    assert STORY_RULE in _prompt(memory_tools=True)
    assert STORY_RULE not in _prompt(memory_tools=False)


def test_the_chronicle_block_tells_a_new_player_it_is_time_for_the_story():
    text = _prompt(chronicle=[(1, "Luciano died.")], is_new=True)

    assert CHRONICLE_HEADER in text
    assert "- day 1: Luciano died." in text
    assert NEW_PLAYER_LINE.format(speaker=NAME) in text


def test_no_chronicle_block_without_any_day():
    text = _prompt(chronicle=[])

    assert CHRONICLE_HEADER not in text


def test_the_chronicle_block_keeps_the_newest_days_within_its_budget():
    days = [(day, "x" * 200) for day in range(1, 31)]

    block = next(
        message.content
        for message in build_prompt(
            "Persona text.", NAME, [], None, **with_recall({"chronicle": days})
        )
        if CHRONICLE_HEADER in message.content
    )

    assert "- day 30: " in block
    assert "- day 1: " not in block
    assert len(block) <= CHRONICLE_PROMPT_CHARS


def test_a_settled_debt_is_written_to_the_chronicle_of_the_game_day(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        goal_id = db.set_goal("get bread", NAME, "minecraft:bread", 5).goal_id
        world = DatedWorld(db, day=3)
        event = _game_event(
            "paid_debt", item="minecraft:bread", goal_id=goal_id, amount=5, remaining=0
        )

        asyncio.run(HandleGameEvent(ConversationStore(), FakeClock(), memories=world)(event))

        assert db.chronicle_recent(12) == [(3, f"{NAME} paid off 5 {item_words('bread')}.")]


def test_a_partial_payment_a_hit_and_an_unknown_day_are_not_written(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        goal_id = db.set_goal("get bread", NAME, "minecraft:bread", 5).goal_id
        partial = _game_event(
            "paid_debt", item="minecraft:bread", goal_id=goal_id, amount=2, remaining=3
        )
        hit = _game_event("hit")
        death = _game_event("player_died")
        handle = HandleGameEvent(ConversationStore(), FakeClock(), memories=DatedWorld(db, None))
        asyncio.run(handle(death))
        asyncio.run(
            HandleGameEvent(ConversationStore(), FakeClock(), memories=DatedWorld(db, 3))(hit)
        )
        asyncio.run(
            HandleGameEvent(ConversationStore(), FakeClock(), memories=DatedWorld(db, 3))(partial)
        )

        assert db.chronicle_recent(12) == []


def test_a_death_is_written_to_the_chronicle_of_the_day(tmp_path: Path):
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        world = DatedWorld(db, day=4)

        asyncio.run(
            HandleGameEvent(ConversationStore(), FakeClock(), memories=world)(
                _game_event("player_died")
            )
        )

        assert db.chronicle_recent(12) == [(4, f"{NAME} died.")]


def test_the_meeting_names_the_summoned_player_and_the_gossiped_one():
    messages = build_meeting_prompt(
        "",
        _briefing_for(gossip_about="Ana"),
        language="en",
        profanity="off",
        epithet=("the Bread Thief", None),
        gossip_epithet=("the Gossip", "the Quiet One"),
    )
    text = "\n".join(message.content for message in messages)

    assert "You call Luciano 'the Bread Thief'." in text
    assert "You call Ana 'the Gossip' (before: 'the Quiet One')." in text
