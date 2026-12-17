from uuid import UUID

import pytest
from generate_invalid_examples import VALID_DIR
from pydantic import ValidationError

from machiavillager.domain.protocol import (
    PlaySoundAction,
    PlaySoundArgs,
    StopFollowingAction,
    StopFollowingArgs,
    parse_message,
)

PLAYER = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"


def test_stop_following_example_parses_as_stop_following_action():
    raw = (VALID_DIR / "action_stop_following.json").read_text(encoding="utf-8")

    assert isinstance(parse_message(raw), StopFollowingAction)


def test_play_sound_example_parses_as_play_sound_action():
    raw = (VALID_DIR / "action_play_sound.json").read_text(encoding="utf-8")

    assert isinstance(parse_message(raw), PlaySoundAction)


@pytest.mark.parametrize(
    "sound", ["villager_yes", "villager_no", "villager_celebrate", "bell", "thunder"]
)
def test_every_allowlisted_sound_is_accepted(sound: str):
    assert PlaySoundArgs(sound=sound).sound == sound


@pytest.mark.parametrize("sound", ["explosion", "Bell", "", "villager_maybe"])
def test_a_sound_outside_the_allowlist_is_rejected(sound: str):
    with pytest.raises(ValidationError):
        PlaySoundArgs(sound=sound)


def test_a_play_sound_extra_field_is_rejected():
    with pytest.raises(ValidationError):
        PlaySoundArgs(sound="bell", volume=3)


def test_a_stop_following_extra_field_is_rejected():
    with pytest.raises(ValidationError):
        StopFollowingArgs(player=UUID(PLAYER), reason="bored")


def test_a_stop_following_without_a_player_is_rejected():
    with pytest.raises(ValidationError):
        StopFollowingArgs()
