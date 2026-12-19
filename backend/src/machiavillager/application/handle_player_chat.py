"""Answers one player_chat: builds the prompt, asks the writer, sends the speak action back."""

import logging
import random
from collections import deque
from collections.abc import Awaitable, Callable
from dataclasses import replace
from typing import Final, NamedTuple

from machiavillager.application.conversation_store import (
    NPC_SPEAKER,
    ConversationStore,
    player_key,
)
from machiavillager.application.debt_tracking import track_debt
from machiavillager.application.gather_facts import gather_facts
from machiavillager.application.history_budget import fit_history
from machiavillager.application.ports import (
    BridgeUnavailable,
    Feeling,
    GameActions,
    GameBridge,
    Goal,
    LineWriter,
    MemoryStore,
    MemoryTools,
    Reply,
    SummaryStore,
    WorldLook,
)
from machiavillager.application.prompt_builder import (
    NO_OPEN_REQUESTS,
    ConversationLine,
    ProfanityLevel,
    PromptMessage,
    SpeakerRecall,
    build_prompt,
)
from machiavillager.application.speak_fit import fit_to_speak
from machiavillager.domain.action_gate import ActionKind, offered_actions
from machiavillager.domain.debt_rules import due_text, item_words
from machiavillager.domain.grudge import (
    SULK_AT,
    SULK_AT_ADORED,
    Grudge,
    Reaction,
    is_sulking,
    react,
)
from machiavillager.domain.ledger import ledger_facts
from machiavillager.domain.npc_state import (
    COORDINATE_PLACEHOLDERS,
    band_for_affinity,
    coordinate_values,
)
from machiavillager.domain.on_his_mind import NO_REPEAT_WINDOW, pick_topic
from machiavillager.domain.perception import Detection, Need, detect, with_player
from machiavillager.domain.perception_gate import offered_kinds
from machiavillager.domain.places import fill_places, mask_places
from machiavillager.domain.protocol import (
    MAX_TIMEOUT_MS,
    PROTOCOL_VERSION,
    BackendAction,
    ComeToAction,
    ComeToArgs,
    Interrupted,
    NpcSnapshot,
    PlayerChatEvent,
    PlaySoundAction,
    PlaySoundArgs,
    Rejected,
    SpeakAction,
    SpeakArgs,
    StopFollowingAction,
    StopFollowingArgs,
    Succeeded,
    SuggestRelationshipAction,
    SuggestRelationshipArgs,
    TerminalStatus,
)
from machiavillager.domain.protocol.common import ItemId, without_none
from machiavillager.domain.rudeness import kindness_floor, rudeness_floor
from machiavillager.domain.story import CHRONICLE_DAYS

logger = logging.getLogger(__name__)

# The mod answers a suggestion at once, so a short wait keeps a silent mod from delaying the speech.
SUGGESTION_TIMEOUT_MS: Final = 5_000
# come_to is instant on the mod side too, so it gets the same short wait.
COME_TIMEOUT_MS: Final = 5_000
# Marks a line he was talked over in the middle of, so the next reply knows it was cut short.
CUT_OFF_MARK: Final = " (cut off)"
IRRITATED_MOOD: Final = "irritated"
# The reason the mod shows for each kind floor value: an apology is +1, warm words are +2.
KINDNESS_REASONS: Final = {1: "apology", 2: "kind words"}
# A caught lie costs a little affinity: small, so one lie never sours a friendship on its own.
LIE_AFFINITY_DELTA: Final = -2
LIE_REASON: Final = "caught in a lie"
# What a refusal reason means in plain words, for the model to react to; the reason is never quoted.
REFUSAL_TEXT: Final = {
    "refused": "he is not in the mood",
    "rate_limited": "he did it a moment ago",
    "busy": "he is in a meeting",
    "npc_unavailable": "he is not around",
    "player_offline": "the player is not online",
    "not_following": "he is not following them",
    "invalid_sound": "that sound is not one he can play",
}
NOT_POSSIBLE: Final = "not possible right now"
# What he is told about a player's rude lines; the reaction picks which one goes in the prompt.
INSULT_HINTS: Final[dict[Reaction, str]] = {
    "stop_it": "They insulted you twice in a few minutes. Tell them, in character, to cut it out.",
    "cold": "That is the third insult in a few minutes. Answer in one short, cold line.",
    "last_word": (
        "That is enough insults. Your whole reply is one short line saying you are done talking "
        "to them until they apologize properly. No joke, no question, nothing else."
    ),
    "forgive": (
        "They apologized more than once. Forgive them grudgingly, in character, "
        "and make them feel it."
    ),
}


class _Prepared(NamedTuple):
    """One reply ready to ask the model: the prompt and what goes with it."""

    messages: list[PromptMessage]
    look: WorldLook | None
    actions: GameActions | None
    tools: MemoryTools | None
    places: dict[str, str]


class _Recall(NamedTuple):
    """What he recalls for one reply: the memory tools and what bears on the speaker."""

    tools: MemoryTools | None
    facts: SpeakerRecall


def _ledger(goals: list[Goal]) -> list[str]:
    """The requests as exact numbers: what the player has paid of what he was asked."""

    return [
        f"{goal.player or 'someone'} has paid {goal.paid} of {goal.amount} {item_words(goal.item)}."
        for goal in goals
        if goal.item is not None and goal.amount is not None
    ]


def conversation_key(event: PlayerChatEvent) -> str:
    """The thread a chat line belongs to: one per player, so it survives silence and restarts."""

    # The mod's conversation id changes after 60 s of silence, which would hide the history.
    return player_key(event.data.player_uuid)


def reply_action(
    event: PlayerChatEvent,
    lines: list[str],
    request_id: str,
    *,
    model: str | None = None,
    latency_ms: int | None = None,
) -> SpeakAction:
    """Build the speak action that answers a chat line. The AI reply and the dev echo share it."""

    # Optional fields are left out instead of passed as None: the models are strict, and an
    # explicit None is refused by the contract.
    private_to = event.data.player_uuid if event.data.addressed == "private" else None
    # Dev info: only the echo and dev-mode replies carry model and latency; the echo passes neither.
    action_fields = without_none(
        conversation_id=event.conversation_id, model=model, latency_ms=latency_ms
    )

    # The reply answers the chat line, so the mod does not count it as unprompted speech.
    return SpeakAction(
        v=PROTOCOL_VERSION,
        type="action",
        request_id=request_id,
        action="speak",
        args=SpeakArgs(**without_none(lines=lines, to=private_to)),
        timeout_ms=MAX_TIMEOUT_MS,
        in_reply_to=event.event_id,
        **action_fields,
    )


def apply_feeling_floors(text: str, feeling: Feeling | None) -> Feeling | None:
    """Pin the model's feeling to what his words deserve: rude lines drop it, kind ones lift it."""

    # Rude words are checked first and win: a line with an insult never gets the kindness floor.
    rude = rudeness_floor(text)
    if rude < 0:
        # A feeling already at or below the floor is kept, so a harsher model reply is not undone.
        if feeling is not None and feeling.affinity_delta <= rude:
            return feeling
        logger.info("feeling floor applied: %d", rude)
        return Feeling(affinity_delta=rude, reason="rude words")

    # Kind words only lift the feeling: a model value already at or above the floor is kept.
    kind = kindness_floor(text)
    if kind > 0 and (feeling is None or feeling.affinity_delta < kind):
        logger.info("feeling floor applied: %d", kind)
        return Feeling(affinity_delta=kind, reason=KINDNESS_REASONS[kind])
    return feeling


def suggest_action(
    event: PlayerChatEvent,
    feeling: Feeling,
    request_id: str,
) -> SuggestRelationshipAction:
    """Build the suggest_relationship action that carries his feeling about the player who spoke."""

    # Every field is set: this action has no optional fields, and the contract refuses a null.
    return SuggestRelationshipAction(
        v=PROTOCOL_VERSION,
        type="action",
        request_id=request_id,
        action="suggest_relationship",
        args=SuggestRelationshipArgs(
            player=event.data.player_uuid,
            affinity_delta=feeling.affinity_delta,
            reason=feeling.reason,
        ),
        timeout_ms=SUGGESTION_TIMEOUT_MS,
        in_reply_to=event.event_id,
    )


def fill_coords(lines: list[str], npc: NpcSnapshot | None) -> list[str]:
    """Put his real coordinates where the model wrote the placeholders, then fit the lines again."""

    # Without game state there is nothing to fill, so the placeholders are dropped, never spoken.
    if npc is None:
        values = dict.fromkeys(COORDINATE_PLACEHOLDERS, "")
    else:
        values = coordinate_values(npc.x, npc.y, npc.z)

    filled = []
    for line in lines:
        for placeholder, value in values.items():
            line = line.replace(placeholder, value)
        filled.append(line)

    # Filling makes a line longer, so the speak limits are applied again afterwards.
    return fit_to_speak(filled)


def come_action(event: PlayerChatEvent, request_id: str) -> ComeToAction:
    """Build the come_to action that sends him to the player who called him."""

    return ComeToAction(
        v=PROTOCOL_VERSION,
        type="action",
        request_id=request_id,
        action="come_to",
        args=ComeToArgs(player=event.data.player_uuid),
        timeout_ms=COME_TIMEOUT_MS,
    )


def _game_action(
    event: PlayerChatEvent, kind: ActionKind, sound: str | None, request_id: str
) -> BackendAction:
    """Build the bridge action that one action tool asks for, for the player who spoke."""

    if kind == "follow":
        return come_action(event, request_id)
    if kind == "stop_following":
        return StopFollowingAction(
            v=PROTOCOL_VERSION,
            type="action",
            request_id=request_id,
            action="stop_following",
            args=StopFollowingArgs(player=event.data.player_uuid),
            timeout_ms=COME_TIMEOUT_MS,
        )

    # The tool checked the name against the allowlist, so the model never sends an unknown sound.
    return PlaySoundAction(
        v=PROTOCOL_VERSION,
        type="action",
        request_id=request_id,
        action="play_sound",
        args=PlaySoundArgs(sound=sound),
        timeout_ms=COME_TIMEOUT_MS,
    )


def _goal_text(goal: Goal, today: int | None) -> str:
    """The request's words, with who owes what and how long is left, when the day is known."""

    if goal.item is None or goal.amount is None:
        return goal.text
    owes = f"{goal.player or 'the player'} owes {goal.amount - goal.paid} of {goal.amount}"
    due = ""
    if goal.due_day is not None and today is not None:
        due = f", {due_text(goal.due_day - today)}"
    return f"{goal.text} ({owes} {item_words(goal.item)}{due})"


def _result_sentence(status: TerminalStatus) -> str:
    """The one sentence the model reads about an action: done, refused with a reason, or not."""

    if isinstance(status, Succeeded):
        return "done"
    if isinstance(status, Rejected):
        return f"refused: {REFUSAL_TEXT.get(status.reason, 'he could not do it')}"
    return "it did not work"


class HandlePlayerChat:
    """Replies to a player's chat in character, remembering what he actually said."""

    def __init__(
        self,
        writer: LineWriter,
        bridge: GameBridge,
        store: ConversationStore,
        read_persona: Callable[[], str],
        profanity: Callable[[], ProfanityLevel],
        new_request_id: Callable[[], str],
        clock: Callable[[], float],
        *,
        show_model: bool = False,
        memories: MemoryStore | None = None,
        roll: Callable[[], float] = random.random,
        on_activity: Callable[[str, str, str | None], None] | None = None,
        summaries: SummaryStore | None = None,
        language: Callable[[], str] = lambda: "en",
    ) -> None:
        self._writer = writer
        self._bridge = bridge
        self._store = store
        self._read_persona = read_persona
        self._profanity = profanity
        # The language he speaks now, read per reply so a change in game applies to the next line.
        self._language = language
        self._new_request_id = new_request_id
        self._clock = clock
        # Dev only: when on, a reply says which model wrote it and how long it took.
        self._show_model = show_model
        # None turns the memory feature off: no notes in the prompt and no memory tools.
        self._memories = memories
        self._in_flight: set[str] = set()
        # Lines held during a reply, per player, in arrival order; they join the thread after it.
        self._pending: dict[str, list[PlayerChatEvent]] = {}
        # Chooses the small-talk topic; injected so a test can pick one.
        self._roll = roll
        # Topics recently offered per player, so the same one does not come back soon.
        self._topics: dict[str, deque[str]] = {}
        # Told after each reply is sent, so the Black Book can count the talk with this player.
        self._on_activity = on_activity
        # None turns the rolling summary off: no older talk is read back into the prompt.
        self._summaries = summaries
        # Grudges are not persisted: a backend restart forgives everyone.
        self._grudges: dict[str, Grudge] = {}

    async def __call__(self, event: PlayerChatEvent) -> None:
        player = event.data.player_uuid

        # A spamming player cannot burn the model budget: one reply per player at a time.
        if player in self._in_flight:
            self._park(event)
            return

        # Read before the line is stored: a player is new only while no line of theirs is kept.
        new_player = self._memories is not None and not self._memories.has_lines(
            conversation_key(event)
        )
        # Stored now because no reply is running, so the thread stays in arrival order.
        self._store_line(event)
        self._in_flight.add(player)
        try:
            # Lines held during a reply join the thread in order, then one reply answers the newest.
            current: PlayerChatEvent | None = event
            while current is not None:
                await self._reply(current, is_new=new_player and current is event)
                current = self._take_pending(player)
        finally:
            # If a reply failed, held lines still join the thread, so none is lost or left stale.
            self._take_pending(player)
            self._in_flight.discard(player)

    def _store_line(self, event: PlayerChatEvent) -> None:
        """Add his chat line to its thread the moment it arrives."""

        # Stored once, here, so no reply adds the same line again.
        player_line = ConversationLine(event.data.player_name, event.data.text, from_npc=False)
        self._store.add(conversation_key(event), player_line, self._clock())

    def _park(self, event: PlayerChatEvent) -> None:
        """Hold a line that arrived mid-reply; it joins the thread after his reply, in order."""

        # Not stored yet: storing it now would put it before his reply to the line in flight.
        player = event.data.player_uuid
        self._pending.setdefault(player, []).append(event)
        logger.info("reply queued event_id=%s", event.event_id)

    def _take_pending(self, player: str) -> PlayerChatEvent | None:
        """Store the lines held during the last reply in order; return the newest to answer."""

        parked = self._pending.pop(player, [])
        if not parked:
            return None

        # Each held line joins the thread now, after his reply, so the prompt keeps arrival order.
        for event in parked:
            self._store_line(event)

        # Only the newest held line gets a reply; the older ones are read from the thread.
        for event in parked[:-1]:
            logger.info("reply superseded event_id=%s", event.event_id)
        return parked[-1]

    async def _reply(self, event: PlayerChatEvent, *, is_new: bool = False) -> None:
        key = conversation_key(event)

        # The grudge decides before any model call: a sulking player gets no reply at all.
        reaction = self._grudge_reaction(event)
        if reaction == "silent":
            logger.info("sulking: silent event_id=%s", event.event_id)
            return

        prepared = await self._prepare(event, key, reaction, is_new)
        npc = event.data.npc
        irritated = npc is not None and npc.mood == IRRITATED_MOOD
        reply = await self._writer.write_reply(
            prepared.messages,
            irritated=irritated,
            look=prepared.look,
            actions=prepared.actions,
            memory=prepared.tools,
        )
        await self._deliver(event, key, reply, prepared.places)

    async def _prepare(
        self, event: PlayerChatEvent, key: str, reaction: Reaction, is_new: bool
    ) -> _Prepared:
        """Everything the model needs for this reply: the prompt, its tools and the place masks."""

        # The thread already ends with his newest line, so the prompt reads it from the store.
        # The store keeps every line; only the newest that fit the token budget reach the model.
        history = fit_history(self._store.recent(key, self._clock()))

        # Only a line that asks about the world costs the mod a round trip; other lines skip it.
        detection = detect(event.data.text)
        needs = with_player(detection.needs, str(event.data.player_uuid))
        facts: list[str] = []
        if needs:
            facts = await gather_facts(self._bridge, needs, self._new_request_id())

        # The model sees tokens for places, never their numbers; the code fills them after.
        facts, places = mask_places(facts)
        # The record he keeps on this player is a fact too, after the world facts it was asked with.
        facts = [*facts, *ledger_facts(event.data.player_name, event.data.ledger)]

        # A line the detector missed may still need the world: the model gets tools for it instead.
        look = self._look_for(event, detection, places)
        actions = self._actions_for(event)
        recall = self._memory_for(event)
        epithet, moments, chronicle = self._story_for(event)
        past_summary = self._past_summary(key)
        topic = self._topic_for(event, actions)

        npc = event.data.npc
        messages = build_prompt(
            self._read_persona(),
            event.data.player_name,
            history,
            npc,
            profanity=self._profanity(),
            language=self._language(),
            addressed=event.data.addressed,
            stance=event.data.stance,
            scheme=event.data.scheme,
            stance_minutes_ago=event.data.stance_minutes_ago,
            facts=facts,
            asked_world=detection.asked_world,
            tools_offered=look is not None,
            actions_offered=actions is not None,
            quiet_seconds=self._store.gap_seconds(key),
            memory_tools=recall.tools is not None,
            on_his_mind=topic,
            insult_hint=INSULT_HINTS.get(reaction),
            recall=replace(
                recall.facts,
                epithet=epithet,
                moments=moments,
                chronicle=chronicle,
                summary=past_summary,
                is_new=is_new,
            ),
        )
        return _Prepared(messages, look, actions, recall.tools, places)

    async def _deliver(
        self, event: PlayerChatEvent, key: str, reply: Reply, places: dict[str, str]
    ) -> None:
        """Speak the reply in the game: feeling first, then the lines, then remember them."""

        npc = event.data.npc
        lines = fill_coords(fill_places(reply.lines, places), npc)

        # Only the count is logged, so a silent reply shows up without any of his words in the log.
        logger.info("reply %s lines=%d", event.event_id, len(reply.lines))

        # Floor reads his newest line only. The dev echo never gets here, so it is never floored.
        feeling = apply_feeling_floors(event.data.text, reply.feeling)

        # The feeling goes first: it is instant, while the speak below can take seconds.
        if feeling is not None:
            await self._suggest(event, feeling)

        # Silence is not a line, so nothing is sent or stored; the player's line is already kept.
        if not lines:
            logger.info("stayed silent event_id=%s", event.event_id)
            return

        # Model and latency are only sent in dev mode; reply_action leaves out a None.
        action = reply_action(
            event,
            lines,
            self._new_request_id(),
            model=reply.model if self._show_model else None,
            latency_ms=reply.latency_ms if self._show_model else None,
        )
        try:
            status = await self._bridge.request(action)
        except BridgeUnavailable:
            logger.info("reply %s not sent: no mod is connected", action.request_id)
            return

        self._remember(key, lines, status)
        logger.info("reply %s finished: %s", action.request_id, status.status)

        if self._on_activity is not None:
            phase = npc.phase if npc is not None else None
            self._on_activity(str(event.data.player_uuid), event.data.player_name, phase)

    def forget_grudges(self) -> None:
        """Forgive everyone: a wiped world starts with no grudges."""

        self._grudges.clear()

    def _grudge_reaction(self, event: PlayerChatEvent) -> Reaction:
        """How he takes this line given his grudge against the player; only lines said to him."""

        # A line said near him never counts, but a sulk still means he ignores everything they say.
        player = str(event.data.player_uuid)
        if event.data.addressed == "near":
            sulking = is_sulking(self._grudges.get(player, Grudge()), self._clock())
            return "silent" if sulking else "normal"

        # Adored players are harder to push into a sulk; the band is read from his affinity.
        npc = event.data.npc
        adored = npc is not None and band_for_affinity(npc.affinity) == "adored"
        grudge, reaction = react(
            self._grudges.get(player, Grudge()),
            rude=rudeness_floor(event.data.text) < 0,
            apology=kindness_floor(event.data.text) > 0,
            now=self._clock(),
            sulk_at=SULK_AT_ADORED if adored else SULK_AT,
        )
        self._grudges[player] = grudge
        return reaction

    def _memory_for(self, event: PlayerChatEvent) -> _Recall:
        """What he recalls of the player who spoke: tools, notes, goals, hearsay, promises, ledger.

        Nothing at all when the memory feature is off.
        """

        if self._memories is None:
            return _Recall(None, SpeakerRecall())
        player = str(event.data.player_uuid)
        name = event.data.player_name
        # The game day from the mod; without it a request shows no time left and is not timed.
        today = event.data.npc.day if event.data.npc is not None else None
        if today is not None:
            self._memories.note_day(today)
        notes = [(note.key, note.text) for note in self._memories.list(player)]
        # Only real requests (an item and an amount) are shown; a free-text goal tracks nothing.
        open_goals = [goal for goal in self._memories.active_goals() if goal.item is not None]
        tools = MemoryTools(
            self._memories,
            player,
            has_memories=bool(notes),
            track_debt=self._debt_tracker(today),
            name=name,
            nudge=self._lie_nudge(event),
            day=today,
        )
        facts = SpeakerRecall(
            notes=notes,
            goals=[(goal.id, _goal_text(goal, today)) for goal in open_goals],
            hearsay=[(item.source, item.text) for item in self._memories.hearsay(name)],
            promises=[(item.kind, item.text) for item in self._memories.active_promises(player)],
            caught_lies=self._memories.caught_lies(player),
            ledger=_ledger(open_goals) or [NO_OPEN_REQUESTS],
        )
        return _Recall(tools, facts)

    def _lie_nudge(self, event: PlayerChatEvent) -> Callable[[], Awaitable[None]]:
        """The small affinity drop for a caught lie, sent as his feeling about a line is."""

        async def nudge() -> None:
            feeling = Feeling(affinity_delta=LIE_AFFINITY_DELTA, reason=LIE_REASON)
            await self._send_quick(
                suggest_action(event, feeling, self._new_request_id()), "feeling"
            )

        return nudge

    def _story_for(
        self, event: PlayerChatEvent
    ) -> tuple[
        tuple[str, str | None] | None, list[tuple[int, int | None, str]], list[tuple[int, str]]
    ]:
        """The name he gives the player, the moments he keeps of them, and the story so far.

        Nothing when the memory feature is off.
        """

        if self._memories is None:
            return None, [], []
        name = event.data.player_name
        epithet = self._memories.epithet(name)
        moments = [(moment.id, moment.day, moment.text) for moment in self._memories.moments(name)]
        return (
            None if epithet is None else (epithet.text, epithet.previous),
            moments,
            self._memories.chronicle_recent(CHRONICLE_DAYS),
        )

    def _past_summary(self, key: str) -> str | None:
        """His rolling summary of the older talk in this thread; None when off or not written."""

        if self._summaries is None:
            return None
        saved = self._summaries.summary(key)
        return None if saved is None else saved[0]

    def _topic_for(self, event: PlayerChatEvent, actions: GameActions | None) -> str | None:
        """A small-talk topic the player has not heard lately; None when it is not small talk."""

        # Action turns and overheard or butt-in lines are about the task, not a chat to fill.
        if actions is not None or event.data.addressed not in ("name", "conversation"):
            return None

        player = str(event.data.player_uuid)
        recent = self._topics.setdefault(player, deque(maxlen=NO_REPEAT_WINDOW))
        topic = pick_topic(recent, self._roll())
        recent.append(topic)
        return topic

    def _actions_for(self, event: PlayerChatEvent) -> GameActions | None:
        """The action tools for this line, each run for the player who spoke; None when none fit."""

        npc = event.data.npc
        # The mod's rule decides whether he comes; the tool is offered only when it said he does.
        comes = npc is not None and npc.if_asked_to_come == "comes"
        offered = offered_actions(event.data.text, comes=comes)
        if not offered:
            return None

        async def run(kind: ActionKind, sound: str | None) -> str:
            return await self._run_action(event, kind, sound)

        return GameActions(offered=offered, run=run)

    async def _run_action(self, event: PlayerChatEvent, kind: ActionKind, sound: str | None) -> str:
        """Send one action and say what happened. Never raises: the model reads the result."""

        try:
            action = _game_action(event, kind, sound, self._new_request_id())
            status = await self._bridge.request(action)
        except BridgeUnavailable:
            logger.info("action %s not sent: no mod is connected", kind)
            return NOT_POSSIBLE
        except Exception as error:
            # Type name only: the error text is kept out of the log, as for the other failures.
            logger.warning("action %s failed: %s", kind, type(error).__name__)
            return NOT_POSSIBLE

        logger.info("action %s finished: %s", kind, status.status)
        return _result_sentence(status)

    def _look_for(
        self,
        event: PlayerChatEvent,
        detection: Detection,
        places: dict[str, str],
    ) -> WorldLook | None:
        """Look tools for a line the detector missed; None when it found a need or gate is shut."""

        # A detected line keeps the prefetch path, and a recipe he cannot name already says so.
        if detection.needs or detection.unresolved:
            return None
        offered = offered_kinds(event.data.text)
        if not offered:
            return None

        player = str(event.data.player_uuid)

        async def fetch(need: Need) -> list[str]:
            # One need per tool call; the shared places dict keeps the tokens unique across calls.
            facts = await gather_facts(
                self._bridge, with_player((need,), player), self._new_request_id()
            )
            masked, _ = mask_places(facts, places)
            return masked

        return WorldLook(offered=offered, fetch=fetch)

    def _debt_tracker(
        self, today: int | None
    ) -> Callable[[int, str, ItemId, int, int], Awaitable[str | None]]:
        """Tracks a request in the game, then records the day it runs out from today's day."""

        async def track(
            goal_id: int, player_name: str, item: ItemId, amount: int, days: int
        ) -> str | None:
            refusal = await self._track_debt(goal_id, player_name, item, amount, days)
            if refusal is None and today is not None and self._memories is not None:
                self._memories.set_due_day(goal_id, today + days)
            return refusal

        return track

    async def _track_debt(
        self, goal_id: int, player_name: str, item: ItemId, amount: int, days: int
    ) -> str | None:
        """Ask the mod to track a request: None once tracked, else the refusal reason."""

        return await track_debt(
            self._bridge, self._new_request_id(), goal_id, player_name, item, amount, days
        )

    async def _suggest(self, event: PlayerChatEvent, feeling: Feeling) -> None:
        """Send the feeling for the player who spoke. Never raises: the speak still goes out."""

        # The reason text is never logged on this side: only the request id and the status.
        await self._send_quick(suggest_action(event, feeling, self._new_request_id()), "feeling")

    async def _send_quick(self, action: BackendAction, label: str) -> None:
        """Send an instant action before the speak. Never raises: the speak still goes out."""

        try:
            status = await self._bridge.request(action)
        except BridgeUnavailable:
            logger.info("%s %s not sent: no mod is connected", label, action.request_id)
            return
        except Exception as error:
            # Type name only: the error text is kept out of the log, as for the other failures.
            logger.warning("%s %s failed: %s", label, action.request_id, type(error).__name__)
            return

        logger.info("%s %s finished: %s", label, action.request_id, status.status)

    def _remember(self, key: str, lines: list[str], status: TerminalStatus) -> None:
        """Store only what he actually got out, so later replies build on what was said."""

        if isinstance(status, Succeeded):
            said = list(lines)
        elif isinstance(status, Interrupted):
            said = lines[: status.spoken]
            if not said:
                return
            said[-1] += CUT_OFF_MARK
        else:
            return

        now = self._clock()
        for text in said:
            self._store.add(key, ConversationLine(NPC_SPEAKER, text, from_npc=True), now)
