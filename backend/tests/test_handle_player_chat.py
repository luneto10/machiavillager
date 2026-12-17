import asyncio
import contextlib
import json
import logging
import re
from datetime import UTC, datetime
from typing import Any
from uuid import UUID

import pytest

from machiavillager.application.conversation_store import ConversationStore
from machiavillager.application.gather_facts import query_action
from machiavillager.application.handle_player_chat import (
    INSULT_HINTS,
    HandlePlayerChat,
    conversation_key,
    reply_action,
)
from machiavillager.application.ports import (
    BridgeUnavailable,
    Feeling,
    GameActions,
    MemoryTools,
    Reply,
    WorldLook,
)
from machiavillager.application.prompt_builder import (
    ON_HIS_MIND_LINE,
    TOOLS_LINE,
    UNKNOWN_WORLD_LINE,
    PromptMessage,
    quiet_line,
)
from machiavillager.domain.on_his_mind import TOPICS
from machiavillager.domain.perception import Need
from machiavillager.domain.protocol import (
    PROTOCOL_VERSION,
    ComeToAction,
    Failed,
    Interrupted,
    NpcSnapshot,
    PlayerChatData,
    PlayerChatEvent,
    PlaySoundAction,
    QueryAction,
    Rejected,
    SpeakAction,
    StopFollowingAction,
    Succeeded,
    SuggestRelationshipAction,
)
from machiavillager.infrastructure.world_memory import open_world

PLAYER_UUID = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"
CONVERSATION_ID = "conv_01HZX8K2M9"
REQUEST_ID = "act_0123456789abcdef"
PERSONA = "Persona text."
NOW = 1000.0


class FakeWriter:
    """Stands in for the LLM. Records each call; can hold until a test releases it."""

    def __init__(
        self,
        lines: tuple[str, ...] = ("Hello.",),
        gate: asyncio.Event | None = None,
        *,
        model: str | None = None,
        latency_ms: int | None = None,
        feeling: Feeling | None = None,
        act: tuple[str, str | None] | None = None,
    ):
        self._act = act
        self._lines = list(lines)
        self._gate = gate
        self._model = model
        self._latency_ms = latency_ms
        self._feeling = feeling
        self.calls: list[tuple[list[PromptMessage], bool]] = []
        self.looks: list[WorldLook | None] = []
        self.actions_seen: list[GameActions | None] = []
        # What each action the model called came back as, in call order.
        self.results: list[str] = []
        # The memory tools each reply was offered, in call order.
        self.memories_seen: list[MemoryTools | None] = []

    async def write_reply(
        self,
        messages: list[PromptMessage],
        *,
        irritated: bool,
        look: WorldLook | None = None,
        actions: GameActions | None = None,
        memory: MemoryTools | None = None,
    ) -> Reply:
        self.calls.append((messages, irritated))
        self.looks.append(look)
        self.actions_seen.append(actions)
        self.memories_seen.append(memory)
        if self._gate is not None:
            await self._gate.wait()
        # The model calls its one action tool, and the result is what it reads back.
        if self._act is not None and actions is not None:
            kind, sound = self._act
            self.results.append(await actions.run(kind, sound))
        return Reply(
            lines=list(self._lines),
            model=self._model,
            latency_ms=self._latency_ms,
            feeling=self._feeling,
        )


class FakeBridge:
    """Stands in for the mod. Returns one chosen status, or raises one chosen error."""

    def __init__(self, status: Any = None, error: Exception | None = None):
        self._status = status
        self._error = error
        self.actions: list[SpeakAction] = []

    async def request(self, action: SpeakAction) -> Any:
        self.actions.append(action)
        if self._error is not None:
            raise self._error
        return self._status


def _succeeded() -> Succeeded:
    return Succeeded(
        v=PROTOCOL_VERSION,
        type="action_status",
        request_id=REQUEST_ID,
        status="succeeded",
    )


def _interrupted(spoken: int, of: int) -> Interrupted:
    return Interrupted(
        v=PROTOCOL_VERSION,
        type="action_status",
        request_id=REQUEST_ID,
        status="interrupted",
        spoken=spoken,
        of=of,
    )


def _failed() -> Failed:
    return Failed(
        v=PROTOCOL_VERSION,
        type="action_status",
        request_id=REQUEST_ID,
        status="failed",
        reason="speak broke",
    )


def _chat_event(
    *,
    text: str = "hi",
    addressed: str = "near",
    event_id: str = "evt_test00000001",
    conversation_id: str | None = None,
    npc: NpcSnapshot | None = None,
    stance: str | None = None,
    scheme: str | None = None,
) -> PlayerChatEvent:
    event_fields: dict[str, Any] = {}
    if conversation_id is not None:
        event_fields["conversation_id"] = conversation_id
    data_fields: dict[str, Any] = {}
    if npc is not None:
        data_fields["npc"] = npc
    # Optional on the contract: a field is sent only when the test gives it, never as null.
    if stance is not None:
        data_fields["stance"] = stance
    if scheme is not None:
        data_fields["scheme"] = scheme
    return PlayerChatEvent(
        v=PROTOCOL_VERSION,
        type="event",
        event_id=event_id,
        event="player_chat",
        occurred_at=datetime(2026, 10, 26, 12, 0, tzinfo=UTC),
        data=PlayerChatData(
            player_uuid=UUID(PLAYER_UUID),
            player_name="Luciano",
            text=text,
            addressed=addressed,
            **data_fields,
        ),
        **event_fields,
    )


def _npc(mood: str, if_asked_to_come: str = "refuses") -> NpcSnapshot:
    return NpcSnapshot(
        phase="seeds",
        mood=mood,
        affinity=40,
        independence=60,
        nearby_players=["Luciano"],
        dimension="minecraft:overworld",
        x=120,
        y=64,
        z=-340,
        if_asked_to_come=if_asked_to_come,
    )


def _handler(
    writer: FakeWriter,
    bridge: FakeBridge,
    store: ConversationStore | None = None,
) -> HandlePlayerChat:
    return HandlePlayerChat(
        writer,
        bridge,
        store or ConversationStore(),
        lambda: PERSONA,
        lambda: "mild",
        lambda: REQUEST_ID,
        lambda: NOW,
    )


def _run(handler: HandlePlayerChat, *events: PlayerChatEvent) -> None:
    async def handle_all() -> None:
        for event in events:
            await handler(event)

    asyncio.run(handle_all())


def _npc_texts(store: ConversationStore, key: str) -> list[str]:
    return [line.text for line in store.recent(key, NOW) if line.from_npc]


def _dialogue(messages: list[PromptMessage]) -> list[tuple[str, str]]:
    """The dialogue as (role, text): system rules left out, player tags stripped from the text."""

    dialogue: list[tuple[str, str]] = []
    for message in messages:
        if message.role == "system":
            continue
        # Player lines are wrapped in a tag for the model; the test compares the words inside it.
        match = re.fullmatch(
            r'<player_line from="[^"]*">(.*)</player_line>', message.content, re.DOTALL
        )
        text = match.group(1) if match else message.content
        dialogue.append((message.role, text))
    return dialogue


def test_history_reaches_the_prompt_on_the_second_line():
    writer = FakeWriter(("Hello.",))
    handler = _handler(writer, FakeBridge(_succeeded()))

    _run(
        handler,
        _chat_event(text="first line", event_id="evt_test00000001"),
        _chat_event(text="second line", event_id="evt_test00000002"),
    )

    second_messages, _ = writer.calls[1]
    assert [m.content for m in second_messages if m.role == "assistant"] == ["Hello."]
    assert any("first line" in m.content for m in second_messages if m.role == "user")
    assert "second line" in second_messages[-1].content


def test_the_scheme_reaches_the_chat_prompt_when_the_band_may_hear_it():
    # An ally hears the plan whatever the affinity, so the state block names the brand.
    writer = FakeWriter(("Hello.",))
    handler = _handler(writer, FakeBridge(_succeeded()))

    _run(handler, _chat_event(npc=_npc("calm"), stance="ally", scheme="legion"))

    state = writer.calls[0][0][3].content
    assert "His plan: the Emerald Empire, built as an empire held by an army" in state


def test_the_plan_stays_out_of_chat_for_a_distrusted_player():
    # Affinity 30 is a distrusted band, so the plan is not said even with a scheme.
    writer = FakeWriter(("Hello.",))
    handler = _handler(writer, FakeBridge(_succeeded()))
    npc = _npc("calm").model_copy(update={"affinity": 30})

    _run(handler, _chat_event(npc=npc, scheme="legion"))

    assert "His plan:" not in writer.calls[0][0][3].content


def test_irritated_mood_asks_for_the_irritated_chain():
    writer = FakeWriter()
    _run(_handler(writer, FakeBridge(_succeeded())), _chat_event(npc=_npc("irritated")))
    _run(
        _handler(writer, FakeBridge(_succeeded())),
        _chat_event(npc=_npc("bored"), event_id="evt_test00000002"),
    )

    assert [irritated for _, irritated in writer.calls] == [True, False]


def test_no_game_state_is_not_irritated():
    writer = FakeWriter()

    _run(_handler(writer, FakeBridge(_succeeded())), _chat_event(npc=None))

    assert writer.calls[0][1] is False


def test_private_chat_answers_only_the_player():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(), bridge), _chat_event(addressed="private"))

    assert bridge.actions[0].args.to == UUID(PLAYER_UUID)


def test_public_chat_has_no_private_recipient():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(), bridge), _chat_event(addressed="near"))

    assert bridge.actions[0].args.to is None


def test_a_twenty_minute_pause_before_a_player_line_reaches_the_prompt():
    writer = FakeWriter()
    clock = [0.0]
    handler = HandlePlayerChat(
        writer,
        FakeBridge(_succeeded()),
        ConversationStore(),
        lambda: PERSONA,
        lambda: "mild",
        lambda: REQUEST_ID,
        lambda: clock[0],
    )

    # The gap is only written into the state block when the game state is known.
    _run(handler, _chat_event(event_id="evt_first0000001", npc=_npc("calm")))
    clock[0] = 20 * 60.0
    _run(handler, _chat_event(event_id="evt_second000001", npc=_npc("calm")))

    first_prompt, second_prompt = [messages for messages, _ in writer.calls]
    # The first line has no earlier line to measure from, so only the second carries the gap.
    assert not any(quiet_line(20) in message.content for message in first_prompt)
    assert any(quiet_line(20) in message.content for message in second_prompt)


def test_reply_points_at_the_event_and_keeps_its_conversation():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(), bridge), _chat_event(conversation_id=CONVERSATION_ID))

    action = bridge.actions[0]
    assert action.in_reply_to == "evt_test00000001"
    assert action.conversation_id == CONVERSATION_ID
    assert action.args.lines == ["Hello."]


def test_succeeded_reply_is_remembered_in_full():
    store = ConversationStore()
    writer = FakeWriter(("Hello.", "Sit down."))

    _run(_handler(writer, FakeBridge(_succeeded()), store), _chat_event())

    recent = store.recent(f"player:{PLAYER_UUID}", NOW)
    assert [(line.speaker, line.text, line.from_npc) for line in recent] == [
        ("Luciano", "hi", False),
        ("Machiavillager", "Hello.", True),
        ("Machiavillager", "Sit down.", True),
    ]


def test_interrupted_reply_remembers_only_what_was_spoken_marked_cut_off():
    store = ConversationStore()
    writer = FakeWriter(("one", "two", "three"))

    _run(_handler(writer, FakeBridge(_interrupted(spoken=2, of=3)), store), _chat_event())

    assert _npc_texts(store, f"player:{PLAYER_UUID}") == ["one", "two (cut off)"]


def test_interrupted_before_any_line_remembers_nothing_from_him():
    store = ConversationStore()

    _run(_handler(FakeWriter(), FakeBridge(_interrupted(spoken=0, of=1)), store), _chat_event())

    assert _npc_texts(store, f"player:{PLAYER_UUID}") == []


def test_failed_reply_remembers_nothing_from_him():
    store = ConversationStore()

    _run(_handler(FakeWriter(), FakeBridge(_failed()), store), _chat_event())

    assert _npc_texts(store, f"player:{PLAYER_UUID}") == []


def test_no_connected_mod_speaks_nothing_and_does_not_raise():
    store = ConversationStore()

    _run(
        _handler(FakeWriter(), FakeBridge(error=BridgeUnavailable("no mod")), store),
        _chat_event(),
    )

    assert _npc_texts(store, f"player:{PLAYER_UUID}") == []


def test_silence_sends_nothing_and_keeps_only_the_player_line(caplog):
    store = ConversationStore()
    bridge = FakeBridge(_succeeded())

    with caplog.at_level(logging.INFO):
        _run(
            _handler(FakeWriter(()), bridge, store),
            _chat_event(event_id="evt_test00000001"),
        )

    recent = store.recent(f"player:{PLAYER_UUID}", NOW)
    assert bridge.actions == []
    assert [(line.text, line.from_npc) for line in recent] == [("hi", False)]
    assert "stayed silent event_id=evt_test00000001" in caplog.text


def test_near_chat_tells_the_model_it_was_overheard():
    writer = FakeWriter()

    _run(_handler(writer, FakeBridge(_succeeded())), _chat_event(addressed="near"))

    system_text = "\n".join(m.content for m in writer.calls[0][0] if m.role == "system")
    assert "Overheard" in system_text


def test_name_chat_is_not_marked_as_overheard():
    writer = FakeWriter()

    _run(_handler(writer, FakeBridge(_succeeded())), _chat_event(addressed="name"))

    system_text = "\n".join(m.content for m in writer.calls[0][0] if m.role == "system")
    assert "Overheard" not in system_text


def test_a_line_held_during_a_reply_joins_the_thread_after_that_reply():
    gate = asyncio.Event()
    writer = FakeWriter(gate=gate)
    bridge = FakeBridge(_succeeded())
    handler = _handler(writer, bridge)

    async def scenario() -> None:
        first = asyncio.create_task(handler(_chat_event(text="A", event_id="evt_test00000001")))
        # One turn lets the first call reach the writer and hold there.
        await asyncio.sleep(0)
        await handler(_chat_event(text="B", event_id="evt_test00000002"))
        gate.set()
        await first

    asyncio.run(scenario())

    # His reply to A sits between A and B, so the prompt for B reads in the order it was said.
    assert _dialogue(writer.calls[1][0]) == [
        ("user", "A"),
        ("assistant", "Hello."),
        ("user", "B"),
    ]
    assert [action.in_reply_to for action in bridge.actions] == [
        "evt_test00000001",
        "evt_test00000002",
    ]


def test_held_lines_join_the_thread_in_order_and_one_reply_answers_the_newest(caplog):
    gate = asyncio.Event()
    writer = FakeWriter(gate=gate)
    bridge = FakeBridge(_succeeded())
    handler = _handler(writer, bridge)

    async def scenario() -> None:
        first = asyncio.create_task(handler(_chat_event(text="A", event_id="evt_test00000001")))
        # One turn lets the first call reach the writer and hold there.
        await asyncio.sleep(0)
        await handler(_chat_event(text="B1", event_id="evt_test00000002"))
        await handler(_chat_event(text="B2", event_id="evt_test00000003"))
        gate.set()
        await first

    with caplog.at_level(logging.INFO):
        asyncio.run(scenario())

    assert len(writer.calls) == 2
    assert [action.in_reply_to for action in bridge.actions] == [
        "evt_test00000001",
        "evt_test00000003",
    ]
    # Each held line appears once, in arrival order, after his reply to A.
    assert _dialogue(writer.calls[1][0]) == [
        ("user", "A"),
        ("assistant", "Hello."),
        ("user", "B1"),
        ("user", "B2"),
    ]
    assert "reply queued event_id=evt_test00000002" in caplog.text
    assert "reply queued event_id=evt_test00000003" in caplog.text
    assert "reply superseded event_id=evt_test00000002" in caplog.text
    assert "reply superseded event_id=evt_test00000003" not in caplog.text


def test_a_reply_cut_off_by_a_held_line_is_remembered_cut_off_before_that_line():
    gate = asyncio.Event()
    writer = FakeWriter(("one", "two"), gate=gate)
    handler = _handler(writer, FakeBridge(_interrupted(spoken=1, of=2)))

    async def scenario() -> None:
        first = asyncio.create_task(handler(_chat_event(text="A", event_id="evt_test00000001")))
        # One turn lets the first call reach the writer and hold there.
        await asyncio.sleep(0)
        await handler(_chat_event(text="B", event_id="evt_test00000002"))
        gate.set()
        await first

    asyncio.run(scenario())

    assert _dialogue(writer.calls[1][0]) == [
        ("user", "A"),
        ("assistant", "one (cut off)"),
        ("user", "B"),
    ]


def test_a_finished_reply_frees_the_player_for_the_next_one():
    writer = FakeWriter()
    bridge = FakeBridge(_succeeded())

    _run(
        _handler(writer, bridge),
        _chat_event(event_id="evt_test00000001"),
        _chat_event(event_id="evt_test00000002"),
    )

    assert len(bridge.actions) == 2


def test_conversation_key_is_always_the_player_even_with_a_conversation_id():
    assert conversation_key(_chat_event(conversation_id=CONVERSATION_ID)) == f"player:{PLAYER_UUID}"
    assert conversation_key(_chat_event()) == f"player:{PLAYER_UUID}"


def test_reply_action_carries_model_and_latency_only_when_given():
    event = _chat_event()

    plain = reply_action(event, ["Hi."], REQUEST_ID)
    shown = reply_action(event, ["Hi."], REQUEST_ID, model="groq:qwen/qwen3.8-27b", latency_ms=480)

    # A line with no model (canned, or a dev echo) leaves both fields off the wire entirely.
    assert "model" not in json.loads(plain.model_dump_json(exclude_none=True))
    assert shown.model == "groq:qwen/qwen3.8-27b"
    assert shown.latency_ms == 480


def test_model_and_latency_are_sent_only_when_show_model_is_on():
    for show_model in (True, False):
        writer = FakeWriter(model="groq:qwen/qwen3.8-27b", latency_ms=480)
        bridge = FakeBridge(status=_succeeded())
        handler = HandlePlayerChat(
            writer,
            bridge,
            ConversationStore(),
            lambda: PERSONA,
            lambda: "mild",
            lambda: REQUEST_ID,
            lambda: NOW,
            show_model=show_model,
        )

        _run(handler, _chat_event())

        action = bridge.actions[0]
        assert action.model == ("groq:qwen/qwen3.8-27b" if show_model else None)
        assert action.latency_ms == (480 if show_model else None)


def test_held_lines_join_the_thread_even_when_the_reply_fails():
    store = ConversationStore()
    gate = asyncio.Event()

    class ExplodingWriter(FakeWriter):
        async def write_reply(self, messages, *, irritated, look=None, actions=None, memory=None):
            await gate.wait()
            raise RuntimeError("provider down")

    handler = _handler(ExplodingWriter(), FakeBridge(_succeeded()), store)

    async def scenario() -> None:
        first = asyncio.create_task(handler(_chat_event(text="first", event_id="evt_test00000001")))
        await asyncio.sleep(0)
        await handler(_chat_event(text="held", event_id="evt_test00000002"))
        gate.set()
        with contextlib.suppress(RuntimeError):
            await first

    asyncio.run(scenario())

    texts = [line.text for line in store.recent(f"player:{PLAYER_UUID}", NOW)]
    assert texts == ["first", "held"]


def test_a_long_thread_reaches_the_writer_trimmed_and_ends_with_the_newest_line():
    store = ConversationStore()
    writer = FakeWriter(("Hello.",))
    handler = _handler(writer, FakeBridge(_succeeded()), store)
    # Long lines, so the token budget keeps only the newest few of the thread.
    texts = [f"{i:02d} " + "word " * 40 for i in range(30)]
    events = [
        _chat_event(text=text, event_id=f"evt_test{i:08d}") for i, text in enumerate(texts, start=1)
    ]

    _run(handler, *events)

    messages, _ = writer.calls[-1]
    dialogue = _dialogue(messages)
    stored = store.recent(f"player:{PLAYER_UUID}", NOW)
    # The store keeps its 20 lines; only the prompt is trimmed.
    assert len(stored) == 20
    assert len(dialogue) < len(stored)
    assert dialogue[-1] == ("user", texts[-1])


class SuggestionFailsBridge(FakeBridge):
    """A mod that fails the suggest_relationship action with one error and speaks normally."""

    def __init__(self, error: Exception):
        super().__init__(_succeeded())
        self._suggestion_error = error

    async def request(self, action: Any) -> Any:
        if isinstance(action, SuggestRelationshipAction):
            self.actions.append(action)
            raise self._suggestion_error
        return await super().request(action)


FEELING = Feeling(affinity_delta=-6, reason="threatened him for real")


def _suggestions(bridge: FakeBridge) -> list[SuggestRelationshipAction]:
    return [a for a in bridge.actions if isinstance(a, SuggestRelationshipAction)]


def _speaks(bridge: FakeBridge) -> list[SpeakAction]:
    return [a for a in bridge.actions if isinstance(a, SpeakAction)]


def test_feeling_is_sent_as_a_suggestion_before_the_speak():
    bridge = FakeBridge(_succeeded())
    event = _chat_event(event_id="evt_test00000001")

    _run(_handler(FakeWriter(feeling=FEELING), bridge), event)

    assert [type(a) for a in bridge.actions] == [SuggestRelationshipAction, SpeakAction]
    suggestion = bridge.actions[0]
    assert suggestion.action == "suggest_relationship"
    assert str(suggestion.args.player) == PLAYER_UUID
    assert suggestion.args.affinity_delta == -6
    assert suggestion.in_reply_to == "evt_test00000001"


@pytest.mark.parametrize("error", [BridgeUnavailable("no mod"), RuntimeError("socket broke")])
def test_a_failed_suggestion_never_blocks_the_speak(error):
    bridge = SuggestionFailsBridge(error)

    _run(_handler(FakeWriter(feeling=FEELING), bridge), _chat_event())

    assert len(_suggestions(bridge)) == 1
    assert [a.args.lines for a in _speaks(bridge)] == [["Hello."]]


def test_reply_without_a_feeling_sends_only_the_speak():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(), bridge), _chat_event())

    assert len(bridge.actions) == 1
    assert isinstance(bridge.actions[0], SpeakAction)


def test_feeling_with_no_lines_sends_only_the_suggestion():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter((), feeling=FEELING), bridge), _chat_event())

    assert [type(a) for a in bridge.actions] == [SuggestRelationshipAction]


def test_the_feeling_reason_is_never_logged_at_info(caplog):
    bridge = FakeBridge(_succeeded())

    with caplog.at_level(logging.INFO):
        _run(_handler(FakeWriter(feeling=FEELING), bridge), _chat_event())

    assert "feeling act_0123456789abcdef finished: succeeded" in caplog.text
    assert "threatened him for real" not in caplog.text


def test_a_rude_line_with_no_model_feeling_sends_the_floor():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(), bridge), _chat_event(text="te odeio"))

    assert [a.args.affinity_delta for a in _suggestions(bridge)] == [-4]


def test_a_milder_insult_with_no_model_feeling_sends_minus_two():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(), bridge), _chat_event(text="Você é um LIXO"))

    suggestion = _suggestions(bridge)[0]
    assert suggestion.args.affinity_delta == -2
    assert suggestion.args.reason == "rude words"


def test_a_rude_line_where_the_model_said_plus_two_sends_the_floor():
    bridge = FakeBridge(_succeeded())

    _run(
        _handler(FakeWriter(feeling=Feeling(affinity_delta=2, reason="kind")), bridge),
        _chat_event(text="cala boca"),
    )

    assert [a.args.affinity_delta for a in _suggestions(bridge)] == [-2]


def test_a_model_feeling_more_negative_than_the_floor_stays():
    bridge = FakeBridge(_succeeded())

    _run(
        _handler(FakeWriter(feeling=Feeling(affinity_delta=-8, reason="real anger")), bridge),
        _chat_event(text="lixo"),
    )

    assert [a.args.affinity_delta for a in _suggestions(bridge)] == [-8]


def test_chupa_meus_ovo_with_no_model_feeling_sends_minus_two():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(), bridge), _chat_event(text="chupa meus ovo"))

    suggestion = _suggestions(bridge)[0]
    assert suggestion.args.affinity_delta == -2
    assert suggestion.args.reason == "rude words"


def test_a_normal_line_sends_no_suggestion():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(), bridge), _chat_event(text="bom dia, amigo"))

    assert _suggestions(bridge) == []


def test_an_apology_with_no_model_feeling_sends_plus_one():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(), bridge), _chat_event(text="desculpa"))

    suggestion = _suggestions(bridge)[0]
    assert suggestion.args.affinity_delta == 1
    assert suggestion.args.reason == "apology"


def test_an_apology_the_model_scored_minus_one_becomes_plus_one():
    bridge = FakeBridge(_succeeded())
    writer = FakeWriter(feeling=Feeling(affinity_delta=-1, reason="still grumpy"))

    _run(_handler(writer, bridge), _chat_event(text="desculpa"))

    assert [a.args.affinity_delta for a in _suggestions(bridge)] == [1]


def test_warm_words_with_no_model_feeling_send_plus_two():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(), bridge), _chat_event(text="te amo"))

    suggestion = _suggestions(bridge)[0]
    assert suggestion.args.affinity_delta == 2
    assert suggestion.args.reason == "kind words"


def test_a_model_feeling_above_the_kindness_floor_stays():
    bridge = FakeBridge(_succeeded())
    writer = FakeWriter(feeling=Feeling(affinity_delta=3, reason="touched"))

    _run(_handler(writer, bridge), _chat_event(text="te amo"))

    assert [a.args.affinity_delta for a in _suggestions(bridge)] == [3]


def test_a_chat_message_makes_exactly_one_writer_call():
    writer = FakeWriter(feeling=Feeling(affinity_delta=1, reason="warm"))
    bridge = FakeBridge(_succeeded())

    # One writer call per message: the reply carries the feeling, with no second call.
    _run(_handler(writer, bridge), _chat_event(text="bom dia"))

    assert len(writer.calls) == 1
    assert [a.args.affinity_delta for a in _suggestions(bridge)] == [1]


def test_a_rude_apology_keeps_the_rudeness_floor():
    bridge = FakeBridge(_succeeded())
    writer = FakeWriter(feeling=Feeling(affinity_delta=2, reason="kind"))

    _run(_handler(writer, bridge), _chat_event(text="desculpa seu idiota"))

    assert [a.args.affinity_delta for a in _suggestions(bridge)] == [-2]


def test_a_threat_with_no_model_feeling_sends_minus_four():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(), bridge), _chat_event(text="queria tanto te matar"))

    suggestion = _suggestions(bridge)[0]
    assert suggestion.args.affinity_delta == -4
    assert suggestion.args.reason == "rude words"


def _rejected(reason: str) -> Rejected:
    return Rejected(
        v=PROTOCOL_VERSION,
        type="action_status",
        request_id=REQUEST_ID,
        status="rejected",
        reason=reason,
    )


def test_follow_me_sends_come_to_and_the_model_reads_done():
    bridge = FakeBridge(_succeeded())
    writer = FakeWriter(("Já vou.",), act=("follow", None))

    _run(_handler(writer, bridge), _chat_event(text="vem aqui", npc=_npc("calm", "comes")))

    assert [type(a) for a in bridge.actions] == [ComeToAction, SpeakAction]
    assert str(bridge.actions[0].args.player) == PLAYER_UUID
    assert writer.results == ["done"]


def test_a_refused_follow_reads_as_refused_in_plain_words():
    writer = FakeWriter(act=("follow", None))

    _run(
        _handler(writer, FakeBridge(_rejected("refused"))),
        _chat_event(text="vem aqui", npc=_npc("calm", "comes")),
    )

    assert writer.results == ["refused: he is not in the mood"]


def test_a_bridge_that_is_down_reads_as_not_possible_right_now():
    writer = FakeWriter(act=("follow", None))

    _run(
        _handler(writer, FakeBridge(error=BridgeUnavailable("no mod"))),
        _chat_event(text="vem aqui", npc=_npc("calm", "comes")),
    )

    assert writer.results == ["not possible right now"]


def test_stop_following_is_sent_as_stop_following():
    bridge = FakeBridge(_succeeded())
    writer = FakeWriter(act=("stop_following", None))

    _run(_handler(writer, bridge), _chat_event(text="para de me seguir"))

    assert [type(a) for a in bridge.actions] == [StopFollowingAction, SpeakAction]
    assert writer.results == ["done"]


def test_play_sound_sends_the_named_sound():
    bridge = FakeBridge(_succeeded())
    writer = FakeWriter(act=("play_sound", "bell"))

    _run(_handler(writer, bridge), _chat_event(text="toca o sino"))

    play = bridge.actions[0]
    assert isinstance(play, PlaySoundAction)
    assert play.args.sound == "bell"
    assert writer.results == ["done"]


def test_plain_chat_offers_no_action_tools():
    writer = FakeWriter()

    _run(_handler(writer, FakeBridge(_succeeded())), _chat_event(text="oi, tudo bem?"))

    assert writer.actions_seen == [None]


def test_follow_is_not_offered_when_the_mod_said_he_refuses():
    writer = FakeWriter(act=("follow", None))
    bridge = FakeBridge(_succeeded())

    _run(_handler(writer, bridge), _chat_event(text="vem aqui", npc=_npc("calm", "refuses")))

    assert writer.results == []
    assert [type(a) for a in bridge.actions] == [SpeakAction]


def test_follow_is_not_offered_without_game_state():
    writer = FakeWriter(act=("follow", None))
    bridge = FakeBridge(_succeeded())

    _run(_handler(writer, bridge), _chat_event(text="vem aqui", npc=None))

    assert [type(a) for a in bridge.actions] == [SpeakAction]


def test_the_old_come_flag_is_gone_from_the_reply():
    assert "come" not in Reply.__dataclass_fields__


def test_each_coordinate_placeholder_is_filled_with_his_real_number():
    bridge = FakeBridge(_succeeded())
    store = ConversationStore()
    writer = FakeWriter(("Tô no Overworld, em x {x}, y {y}, z {z}.",))

    _run(_handler(writer, bridge, store), _chat_event(text="cadê você?", npc=_npc("calm")))

    assert bridge.actions[0].args.lines == ["Tô no Overworld, em x 120, y 64, z -340."]
    assert _npc_texts(store, f"player:{PLAYER_UUID}") == [
        "Tô no Overworld, em x 120, y 64, z -340."
    ]


def test_he_may_give_only_some_coordinates_in_his_own_words():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(("Lá pelo {x}, {z}.",)), bridge), _chat_event(npc=_npc("calm")))

    assert bridge.actions[0].args.lines == ["Lá pelo 120, -340."]


def test_without_game_state_the_coordinate_placeholders_are_dropped():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(("Tô por aqui {x} {y} {z}",)), bridge), _chat_event(npc=None))

    assert bridge.actions[0].args.lines == ["Tô por aqui"]


def test_a_filled_line_still_fits_the_speak_limit():
    bridge = FakeBridge(_succeeded())
    long_line = "a" * 240 + " {x}, {y}, {z}"

    _run(_handler(FakeWriter((long_line,)), bridge), _chat_event(npc=_npc("calm")))

    assert all(len(line) <= 256 for line in bridge.actions[0].args.lines)


def _succeeded_with(facts: list[str]) -> Succeeded:
    return Succeeded(
        v=PROTOCOL_VERSION,
        type="action_status",
        request_id=REQUEST_ID,
        status="succeeded",
        facts=facts,
    )


def test_small_talk_sends_no_query_and_only_the_speak():
    bridge = FakeBridge(_succeeded())

    _run(_handler(FakeWriter(), bridge), _chat_event(text="oi"))

    assert [type(a) for a in bridge.actions] == [SpeakAction]


def test_a_world_question_asks_once_before_the_speak_and_the_prompt_gets_the_facts():
    fact = "nearest village at x=-1569 z=-334, about 212 blocks NE"
    bridge = FakeBridge(_succeeded_with([fact]))
    writer = FakeWriter()

    _run(
        _handler(writer, bridge),
        _chat_event(text="onde fica a aldeia mais proxima?"),
    )

    assert [type(a) for a in bridge.actions] == [QueryAction, SpeakAction]
    system_text = "\n".join(m.content for m in writer.calls[0][0] if m.role == "system")
    assert "- nearest village at {place1}, about 212 blocks NE" in system_text
    assert "-1569" not in system_text


def test_the_place_token_in_his_line_is_filled_with_the_real_numbers():
    fact = "nearest village at x=-1569 z=-334, about 212 blocks NE"
    bridge = FakeBridge(_succeeded_with([fact]))

    _run(
        _handler(FakeWriter(("fica em {place1}, uns 212 blocos",)), bridge),
        _chat_event(text="onde fica a aldeia mais proxima?"),
    )

    assert bridge.actions[-1].args.lines == ["fica em -1569, -334, uns 212 blocos"]


def test_a_question_about_himself_asks_the_mod_for_the_player_by_uuid():
    fact = "Luciano: health 14/20, hunger 12/20"
    bridge = FakeBridge(_succeeded_with([fact]))
    writer = FakeWriter()

    _run(_handler(writer, bridge), _chat_event(text="quanta vida eu tenho?"))

    query = bridge.actions[0]
    assert isinstance(query, QueryAction)
    assert [(item.kind, item.arg) for item in query.args.queries] == [("player", PLAYER_UUID)]
    prompt_text = "\n".join(m.content for m in writer.calls[0][0])
    assert fact in prompt_text


def test_a_query_need_with_no_arg_leaves_the_arg_off_the_wire():
    action = query_action((Need("world"),), REQUEST_ID)

    item = json.loads(action.model_dump_json(exclude_none=True))["args"]["queries"][0]
    assert item == {"kind": "world"}


def test_a_line_the_detector_recognises_keeps_the_prefetch_and_gets_no_look():
    writer = FakeWriter()
    bridge = FakeBridge(_succeeded_with(["nearest village at x=-1569 z=-334"]))

    _run(_handler(writer, bridge), _chat_event(text="onde fica a aldeia mais proxima?"))

    assert writer.looks == [None]
    assert [type(a) for a in bridge.actions] == [QueryAction, SpeakAction]


def test_small_talk_gets_no_look_and_no_query():
    writer = FakeWriter()
    bridge = FakeBridge(_succeeded())

    _run(_handler(writer, bridge), _chat_event(text="oi, tudo bem?"))

    assert writer.looks == [None]
    assert [type(a) for a in bridge.actions] == [SpeakAction]


def test_an_unusual_world_line_gets_the_look_tools_and_no_unknown_line():
    writer = FakeWriter()

    _run(
        _handler(writer, FakeBridge(_succeeded())),
        _chat_event(text="me fala do clima dessa regiao"),
    )

    look = writer.looks[0]
    assert look is not None
    assert "world" in look.offered
    system_text = "\n".join(m.content for m in writer.calls[0][0] if m.role == "system")
    assert TOOLS_LINE in system_text
    assert UNKNOWN_WORLD_LINE not in system_text


def test_a_look_fetch_asks_the_mod_for_the_player_by_uuid_and_masks_places():
    writer = FakeWriter()
    bridge = FakeBridge(_succeeded_with(["nearest village at x=-1569 z=-334"]))

    _run(_handler(writer, bridge), _chat_event(text="me fala do clima dessa regiao"))

    async def fetch_player() -> list[str]:
        return await writer.looks[0].fetch(Need("player"))

    facts = asyncio.run(fetch_player())
    query = bridge.actions[-1]
    assert isinstance(query, QueryAction)
    assert [(item.kind, item.arg) for item in query.args.queries] == [("player", PLAYER_UUID)]
    assert facts == ["nearest village at {place1}"]


def _memory_handler(writer: FakeWriter, memories) -> HandlePlayerChat:
    return HandlePlayerChat(
        writer,
        FakeBridge(_succeeded()),
        ConversationStore(),
        lambda: PERSONA,
        lambda: "mild",
        lambda: REQUEST_ID,
        lambda: NOW,
        memories=memories,
    )


def _notes_text(messages: list[PromptMessage]) -> str:
    return "\n".join(m.content for m in messages if m.role == "system")


def test_only_the_speaking_players_notes_reach_the_prompt(tmp_path):
    stranger = "11111111-2222-4333-8444-555555555555"
    writer = FakeWriter()
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        db.remember(PLAYER_UUID, "name", "Lu")
        db.remember(stranger, "secret", "Stranger note")

        _run(_memory_handler(writer, db), _chat_event())

    system_text = _notes_text(writer.calls[0][0])
    assert "- name: Lu" in system_text
    assert "Stranger note" not in system_text


def test_notes_still_reach_the_prompt_after_the_world_is_reopened(tmp_path):
    writer = FakeWriter()
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        db.remember(PLAYER_UUID, "name", "Lu")

    with contextlib.closing(open_world(tmp_path, "w")) as reopened:
        _run(_memory_handler(writer, reopened), _chat_event())

    assert "- name: Lu" in _notes_text(writer.calls[0][0])


def test_the_memory_tools_are_offered_for_the_speaking_player(tmp_path):
    writer = FakeWriter()
    with contextlib.closing(open_world(tmp_path, "w")) as db:
        db.remember(PLAYER_UUID, "name", "Lu")

        _run(_memory_handler(writer, db), _chat_event())

    tools = writer.memories_seen[0]
    assert tools is not None
    assert str(tools.player) == PLAYER_UUID
    assert tools.has_memories is True


def test_with_memory_off_no_tools_are_offered_and_no_notes_are_read():
    writer = FakeWriter()

    _run(_handler(writer, FakeBridge(_succeeded())), _chat_event())

    assert writer.memories_seen == [None]
    assert "What you noted" not in _notes_text(writer.calls[0][0])


def _topic_handler(writer: FakeWriter, roll) -> HandlePlayerChat:
    return HandlePlayerChat(
        writer,
        FakeBridge(_succeeded()),
        ConversationStore(),
        lambda: PERSONA,
        lambda: "mild",
        lambda: REQUEST_ID,
        lambda: NOW,
        roll=roll,
    )


def _topic_line(topic: str) -> str:
    return ON_HIS_MIND_LINE.format(topic=topic)


def _player_event(player: str, event_id: str, addressed: str = "name") -> PlayerChatEvent:
    event = _chat_event(text="oi", addressed=addressed, event_id=event_id)
    data = event.data.model_copy(update={"player_uuid": UUID(player)})
    return event.model_copy(update={"data": data})


def test_a_small_talk_reply_gets_a_topic_in_the_prompt():
    writer = FakeWriter()

    _run(_topic_handler(writer, roll=lambda: 0.0), _chat_event(text="oi", addressed="name"))

    system_text = "\n".join(m.content for m in writer.calls[0][0] if m.role == "system")
    assert _topic_line(TOPICS[0]) in system_text.splitlines()


def test_the_same_topic_is_not_offered_twice_in_a_row_to_one_player():
    writer = FakeWriter()
    handler = _topic_handler(writer, roll=lambda: 0.0)

    _run(
        handler,
        _player_event(PLAYER_UUID, "evt_test00000001"),
        _player_event(PLAYER_UUID, "evt_test00000002"),
    )

    first_system = "\n".join(m.content for m in writer.calls[0][0] if m.role == "system")
    second_system = "\n".join(m.content for m in writer.calls[1][0] if m.role == "system")
    assert _topic_line(TOPICS[0]) in first_system.splitlines()
    assert _topic_line(TOPICS[1]) in second_system.splitlines()
    assert _topic_line(TOPICS[0]) not in second_system.splitlines()


def test_another_player_keeps_an_independent_topic_history():
    other = "11111111-2222-4333-8444-555555555555"
    writer = FakeWriter()
    handler = _topic_handler(writer, roll=lambda: 0.0)

    _run(
        handler,
        _player_event(PLAYER_UUID, "evt_test00000001"),
        _player_event(other, "evt_test00000002"),
        _player_event(PLAYER_UUID, "evt_test00000003"),
    )

    lines = ["\n".join(m.content for m in messages) for messages, _ in writer.calls]
    assert _topic_line(TOPICS[0]) in lines[1].splitlines()
    assert _topic_line(TOPICS[1]) in lines[2].splitlines()


@pytest.mark.parametrize("addressed", ["butt_in", "near"])
def test_no_topic_is_offered_when_he_is_butting_in_or_overhearing(addressed):
    writer = FakeWriter()

    _run(
        _topic_handler(writer, roll=lambda: 0.0),
        _player_event(PLAYER_UUID, "evt_test00000001", addressed=addressed),
    )

    assert "On his mind today" not in "\n".join(m.content for m in writer.calls[0][0])


def test_no_topic_is_offered_when_an_action_tool_is_offered():
    writer = FakeWriter()

    _run(
        _topic_handler(writer, roll=lambda: 0.0),
        _chat_event(text="vem aqui", addressed="name", npc=_npc("calm", "comes")),
    )

    assert writer.actions_seen[0] is not None
    assert "On his mind today" not in "\n".join(m.content for m in writer.calls[0][0])


def _clocked_handler(
    writer: FakeWriter, bridge: FakeBridge, clock: list[float]
) -> HandlePlayerChat:
    return HandlePlayerChat(
        writer,
        bridge,
        ConversationStore(),
        lambda: PERSONA,
        lambda: "mild",
        lambda: REQUEST_ID,
        lambda: clock[0],
    )


def _numbered_line(text: str, n: int, *, addressed: str = "name", npc=None) -> PlayerChatEvent:
    return _chat_event(text=text, addressed=addressed, npc=npc, event_id=f"evt_grudge{n:06d}")


def _system_text(messages: list[PromptMessage]) -> str:
    return "\n".join(m.content for m in messages if m.role == "system")


def test_four_insults_then_silence_with_no_model_call_and_no_speak(caplog):
    writer = FakeWriter()
    bridge = FakeBridge(_succeeded())
    clock = [0.0]
    handler = _clocked_handler(writer, bridge, clock)

    for n in range(4):
        clock[0] = float(n)
        _run(handler, _numbered_line("idiota", n))

    assert len(writer.calls) == 4
    assert INSULT_HINTS["stop_it"] in _system_text(writer.calls[1][0])
    assert INSULT_HINTS["cold"] in _system_text(writer.calls[2][0])
    assert INSULT_HINTS["last_word"] in _system_text(writer.calls[3][0])

    clock[0] = 4.0
    with caplog.at_level(logging.INFO):
        _run(handler, _numbered_line("oi", 4))

    assert len(writer.calls) == 4
    assert len(_speaks(bridge)) == 4
    assert "sulking: silent" in caplog.text


def test_two_spaced_apologies_forgive_him_and_the_next_insult_starts_over():
    writer = FakeWriter()
    bridge = FakeBridge(_succeeded())
    clock = [0.0]
    handler = _clocked_handler(writer, bridge, clock)

    for n in range(4):
        clock[0] = float(n)
        _run(handler, _numbered_line("idiota", n))
    # The first apology and the one too soon after it get no reply and count for nothing.
    clock[0] = 10.0
    _run(handler, _numbered_line("desculpa", 4))
    clock[0] = 15.0
    _run(handler, _numbered_line("desculpa", 5))
    assert len(writer.calls) == 4

    clock[0] = 40.0
    _run(handler, _numbered_line("desculpa", 6))
    assert len(writer.calls) == 5
    assert INSULT_HINTS["forgive"] in _system_text(writer.calls[4][0])

    clock[0] = 50.0
    _run(handler, _numbered_line("idiota", 7))
    assert len(writer.calls) == 6
    last_system = _system_text(writer.calls[5][0])
    assert not any(hint in last_system for hint in INSULT_HINTS.values())


def test_lines_said_near_him_never_count_toward_a_sulk():
    writer = FakeWriter()
    clock = [0.0]
    handler = _clocked_handler(writer, FakeBridge(_succeeded()), clock)

    for n in range(4):
        clock[0] = float(n)
        _run(handler, _numbered_line("idiota", n, addressed="near"))
    clock[0] = 4.0
    _run(handler, _numbered_line("idiota", 4))

    assert len(writer.calls) == 5
    assert not any(hint in _system_text(writer.calls[4][0]) for hint in INSULT_HINTS.values())


def test_while_sulking_he_ignores_lines_said_near_him_too():
    writer = FakeWriter()
    clock = [0.0]
    handler = _clocked_handler(writer, FakeBridge(_succeeded()), clock)

    for n in range(4):
        clock[0] = float(n)
        _run(handler, _numbered_line("idiota", n))
    clock[0] = 4.0
    _run(handler, _numbered_line("Machiavillager is quiet today", 4, addressed="near"))

    assert len(writer.calls) == 4


def test_an_adored_player_is_sulked_at_only_after_six_insults():
    npc = _npc("calm").model_copy(update={"affinity": 90})
    writer = FakeWriter()
    bridge = FakeBridge(_succeeded())
    clock = [0.0]
    handler = _clocked_handler(writer, bridge, clock)

    for n in range(5):
        clock[0] = float(n)
        _run(handler, _numbered_line("idiota", n, npc=npc))
    assert len(writer.calls) == 5
    assert INSULT_HINTS["cold"] in _system_text(writer.calls[2][0])
    assert not any(hint in _system_text(writer.calls[4][0]) for hint in INSULT_HINTS.values())

    clock[0] = 5.0
    _run(handler, _numbered_line("idiota", 5, npc=npc))
    assert INSULT_HINTS["last_word"] in _system_text(writer.calls[5][0])

    clock[0] = 6.0
    _run(handler, _numbered_line("oi", 6, npc=npc))
    assert len(writer.calls) == 6
