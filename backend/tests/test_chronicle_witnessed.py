from uuid import UUID

import pytest

from machiavillager.application.handle_game_event import _chronicle_line
from machiavillager.domain.protocol import GameEventData

PLAYER = "11111111-1111-1111-1111-111111111111"


def _data(kind: str) -> GameEventData:
    return GameEventData(player_uuid=UUID(PLAYER), player_name="Luciano", kind=kind, count=1)


@pytest.mark.parametrize(
    ("kind", "expected"),
    [
        ("villager_killed", "Luciano killed a villager in front of him."),
        ("iron_golem_killed", "Luciano killed an iron golem in front of him."),
    ],
)
def test_a_kill_he_witnessed_is_history(kind: str, expected: str):
    assert _chronicle_line(_data(kind), 0) == expected


def test_a_few_blocks_broken_are_not_history():
    assert _chronicle_line(_data("blocks_broken"), 0) is None
