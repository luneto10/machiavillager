"""What each kind of line may carry. Pure: the validator and the prompt builder read this table."""

from dataclasses import dataclass
from typing import Final, Literal

from machiavillager.domain.protocol.common import LineKind, NpcBand, NpcSituation

# The situations whose mutter names a player in every line: the debtor, and a player whose request
# ended.
PLAYER_SITUATIONS: Final[frozenset[NpcSituation]] = frozenset(
    {"debtor_near", "failed_request_near", "delivered_request_near", "returned_near"}
)

# How a kind uses {player}: never, whenever it fits, at most once, or in every line.
PlayerUse = Literal["none", "optional", "once", "required"]


@dataclass(frozen=True)
class KindSpec:
    """The placeholders one kind of line carries, and the few other traits that set it apart."""

    player: PlayerUse
    # True: {x} and {z} are in every line. False: neither is in any line.
    coordinates: bool = False
    # A mutter is said to himself, so it may start lowercase; the rest are spoken to someone.
    to_himself: bool = False
    # Said in a meeting he summoned, so each line has to stand on its own.
    meeting: bool = False
    # Talks about his plans: how much he tells depends on his trust in the player.
    secret: bool = False
    # Muttered about the world around him, so it may carry a situation; only mutter does.
    uses_situation: bool = False

    @property
    def braceless(self) -> bool:
        """Whether no brace of any kind may reach the mod's speech."""

        # A line that names nobody and points nowhere has no use for a placeholder.
        return self.player == "none" and not self.coordinates


# One entry per LineKind. A kind added to the contract fails the lookup here, not silently.
KIND_SPECS: Final[dict[LineKind, KindSpec]] = {
    "bark": KindSpec(player="optional"),
    "hint": KindSpec(player="optional", coordinates=True),
    "mutter": KindSpec(player="none", to_himself=True, uses_situation=True),
    "hurt": KindSpec(player="once"),
    "teleport": KindSpec(player="none"),
    "meeting_opening": KindSpec(player="required", meeting=True),
    "meeting_status": KindSpec(player="none", meeting=True, secret=True),
    "meeting_village": KindSpec(player="optional", coordinates=True, meeting=True),
    "meeting_bond": KindSpec(player="none", meeting=True),
    "meeting_independence": KindSpec(player="none", meeting=True, secret=True),
    "meeting_closing": KindSpec(player="none", meeting=True),
    "meeting_rude": KindSpec(player="none", meeting=True),
}


def check_situation(kind: LineKind, band: NpcBand | None, situation: NpcSituation | None) -> None:
    """Refuse a situation on any kind but mutter, or one sent together with a band."""

    if situation is None:
        return
    if not KIND_SPECS[kind].uses_situation:
        raise ValueError(f"situation is only for mutter, not {kind}")
    if band is not None:
        raise ValueError("a situation never comes with a band")
