import asyncio
import random

from machiavillager.application.story_seed import RETRY_SECONDS, StoryKeeper
from machiavillager.application.story_seed_prompt import (
    MAX_SEED_LENGTH,
    clamp_story_seed,
    story_seed_prompt,
    with_story,
)
from machiavillager.domain.story_seed import MOTIF_COUNT, MOTIFS_LABEL, SLOTS, roll_ingredients
from machiavillager.infrastructure.world_memory import WorldDatabase


class FakeStore:
    def __init__(self, seed: str | None = None) -> None:
        self.seed = seed

    def story_seed(self) -> str | None:
        return self.seed

    def save_story_seed(self, text: str) -> None:
        self.seed = text


class FakeWriter:
    has_models = True

    def __init__(self, text: str | None) -> None:
        self.text = text
        self.asked = 0

    async def write_seed(self, messages):
        self.asked += 1
        return self.text


def _keeper(writer, store, clock=lambda: 0.0):
    return StoryKeeper(writer, store, lambda: "persona", clock, language=lambda: "English")


async def _settle(keeper: StoryKeeper) -> None:
    if keeper._task is not None:
        await keeper._task


def test_the_dice_pick_one_per_slot_and_a_few_motifs():
    picks = roll_ingredients(random.Random(1))

    assert set(picks) == {*SLOTS, MOTIFS_LABEL}
    assert len(picks[MOTIFS_LABEL].split(", ")) == MOTIF_COUNT


def test_two_worlds_roll_different_stories():
    assert roll_ingredients(random.Random(1)) != roll_ingredients(random.Random(2))


def test_the_prompt_carries_every_ingredient_as_its_own_line():
    picks = roll_ingredients(random.Random(1))

    user = story_seed_prompt(picks, "persona", "English")[-1].content

    assert all(f"{label}: {pick}" in user for label, pick in picks.items())


def test_the_story_is_cut_at_the_limit_and_an_empty_one_is_dropped():
    assert clamp_story_seed("   ") is None
    assert len(clamp_story_seed("word " * 500)) <= MAX_SEED_LENGTH


def test_the_persona_carries_the_story_only_when_there_is_one():
    assert with_story("persona", None) == "persona"
    assert "Wound: a tale" in with_story("persona", "Wound: a tale")


def test_a_world_without_a_story_gets_one_and_keeps_it():
    async def run():
        store, writer = FakeStore(), FakeWriter("Wound: x")
        keeper = _keeper(writer, store)
        keeper.check()
        await _settle(keeper)
        keeper.check()
        return store, writer

    store, writer = asyncio.run(run())

    assert store.seed == "Wound: x"
    assert writer.asked == 1


def test_a_failed_write_waits_before_asking_again():
    async def run():
        now = [0.0]
        store, writer = FakeStore(), FakeWriter(None)
        keeper = _keeper(writer, store, lambda: now[0])
        keeper.check()
        await _settle(keeper)
        keeper.check()
        now[0] = RETRY_SECONDS + 1
        keeper.check()
        await _settle(keeper)
        return writer

    assert asyncio.run(run()).asked == 2


def test_the_story_is_saved_in_the_world_file_and_wiped_with_it(tmp_path):
    world = WorldDatabase(tmp_path / "w.sqlite")

    assert world.story_seed() is None
    world.save_story_seed("Wound: a tale")
    assert world.story_seed() == "Wound: a tale"
    world.save_story_seed("Wound: another")
    assert world.story_seed() == "Wound: another"
    world.wipe()
    assert world.story_seed() is None
