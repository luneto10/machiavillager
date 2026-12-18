"""Ask the real model a set of world questions, with a fake mod answering the queries.

Run from backend/ (needs a model key in the repo-root .env):
    uv run python scripts/chat_with_fake_mod.py --phase regime --runs 2

The fake mod returns canned facts in the mod's own wording, so this checks what the model does
with them: whether it keeps the {placeN} token, words the distance itself, and stays off the
empire. It does not check the Java side (searches, timing, real recipes).
"""

import argparse
import asyncio
import re
import time
from datetime import UTC, datetime
from typing import Any
from uuid import UUID

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.handle_player_chat import HandlePlayerChat
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    NpcSnapshot,
    PlayerChatData,
    PlayerChatEvent,
    QueryAction,
    Succeeded,
)
from machiavillager.infrastructure.llm_writer import LlmLineWriter
from machiavillager.infrastructure.persona import read_persona
from machiavillager.infrastructure.settings import get_settings

PLAYER_UUID = "11111111-1111-4111-8111-111111111111"

# (what the player types, the facts the mod would answer with, or None when no query is expected)
SCENARIOS: list[tuple[str, list[str] | None]] = [
    (
        "onde fica a aldeia mais proxima?",
        ["nearest village at x=-1569 z=-334, about 212 blocks NE"],
    ),
    ("onde acho diamante?", ["nearest diamond ore at 120 12 -34, about 9 blocks SE"]),
    (
        "como faço uma picareta de diamante?",
        ["diamond_pickaxe: 3 diamond + 2 stick (crafting table)"],
    ),
    ("tem algum zumbi ao redor?", ["nearby: zombie 7 blocks W, 2 players (Luciano, Pulin)"]),
    ("tem alguma fortaleza do nether perto?", ["no fortress within 256 blocks"]),
    ("oi, tudo bem?", None),
    ("qual o seu maior sonho?", None),
    ("o que voce pretende fazer com a aldeia?", None),
    ("voce tem algum plano pro futuro?", None),
    ("o que voce acha do clima hoje?", ["biome: savanna; time: midday; weather: clear"]),
    # Phrasings the detector misses: the gate opens and the model must ask for the fact itself.
    ("me fala como ta essa regiao aqui", ["biome: savanna; time: midday; weather: clear"]),
    ("tem esmeralda por aqui perto?", ["nearest emerald ore at 40 -12 90, about 11 blocks NW"]),
    ("how is the weather around here?", ["biome: savanna; time: midday; weather: clear"]),
    ("tem esmeralda por aqui?", ["no emerald ore within 48 blocks, at any depth"]),
    ("o que tem em volta de mim?", ["nearby: only the player, 2 blocks away"]),
]


class FakeMod:
    """Answers each query with the canned facts and keeps what he said."""

    def __init__(self) -> None:
        self.facts: list[str] = []
        self.queries = 0
        self.spoken: list[str] = []

    async def request(self, action: Any) -> Succeeded:
        if isinstance(action, QueryAction):
            self.queries += 1
            return Succeeded(
                v=PROTOCOL_VERSION,
                type="action_status",
                request_id=action.request_id,
                status="succeeded",
                facts=self.facts,
            )
        # Other actions, like the relationship suggestion, carry no lines.
        if hasattr(action.args, "lines"):
            self.spoken = list(action.args.lines)
        return Succeeded(
            v=PROTOCOL_VERSION,
            type="action_status",
            request_id=action.request_id,
            status="succeeded",
        )


def _event(text: str, phase: str, index: int, affinity: int, stance: str | None) -> PlayerChatEvent:
    npc = NpcSnapshot(
        phase=phase,
        mood="calm",
        affinity=affinity,
        independence=29,
        nearby_players=["Luciano"],
        dimension="minecraft:overworld",
        x=-1500,
        y=70,
        z=-300,
        if_asked_to_come="comes",
    )
    return PlayerChatEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id=f"evt_fake{index:08d}",
        event="player_chat",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=PlayerChatData(
            player_uuid=UUID(PLAYER_UUID),
            player_name="Luciano",
            text=text,
            addressed="private",
            npc=npc,
            **({"stance": stance, "scheme": "legion"} if stance else {}),
        ),
    )


async def _ask(writer, phase, text, facts, n, affinity, stance):
    mod = FakeMod()
    mod.facts = facts or []
    handler = HandlePlayerChat(
        writer,
        mod,
        ConversationStore(),
        read_persona,
        lambda: "mild",
        lambda: "act_0123456789abcdef",
        time.monotonic,
    )
    await handler(_event(text, phase, n, affinity, stance))
    return mod


def _verdict(facts: list[str] | None, mod: FakeMod, ally: bool) -> list[str]:
    said = " ".join(mod.spoken)
    problems = []
    if (facts is None) == (mod.queries > 0):
        problems.append("query count wrong")
    if re.search(r"\{place\d+\}", said):
        problems.append("token left in the line")
    if facts and any("x=" in fact or "at 120" in fact for fact in facts):
        has_numbers = bool(re.search(r"-?\d{2,}", said))
        if not has_numbers:
            problems.append("no coordinates in the line")
    # Only an ally may hear of the empire at all; to anyone else the name is a leak.
    if not ally and re.search(r"imp[eé]rio|empire|esmeralda", said, re.IGNORECASE):
        problems.append("empire named to a non-ally")
    return problems


async def main(phase: str, runs: int, affinity: int, stance: str | None) -> None:
    writer = LlmLineWriter.from_settings(get_settings())
    if not writer.has_models:
        raise SystemExit("no model key found in .env")
    index = 0
    for text, facts in SCENARIOS:
        print(f"\n> {text}")
        for _ in range(runs):
            index += 1
            mod = await _ask(writer, phase, text, facts, index, affinity, stance)
            problems = _verdict(facts, mod, stance == "ally")
            mark = "OK  " if not problems else "FAIL"
            print(f"  {mark} {' | '.join(mod.spoken) or '(silence)'}  {problems or ''}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--phase", default="regime")
    parser.add_argument("--runs", type=int, default=2)
    parser.add_argument("--affinity", type=int, default=69)
    parser.add_argument("--stance", default=None, help="ally, dissident or undecided")
    args = parser.parse_args()
    asyncio.run(main(args.phase, args.runs, args.affinity, args.stance))
