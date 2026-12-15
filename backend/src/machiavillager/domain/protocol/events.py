"""Events the mod reports to the backend: player_chat, dev_model, lines_needed, meeting_needed
and meeting_reply.

New events go in this file, then add them to the ModEvent union below and to the Message union in
__init__.py.
"""

from typing import Annotated, Literal

from pydantic import AwareDatetime, Field, model_validator

from machiavillager.domain.protocol.common import (
    MAX_HORIZONTAL_COORDINATE,
    MAX_MEETING_TOPICS,
    MAX_NEARBY_PLAYERS,
    MAX_RELATIONSHIP_SCORE,
    MAX_VERTICAL_COORDINATE,
    MIN_MEETING_TOPICS,
    MIN_RELATIONSHIP_SCORE,
    ChatAddress,
    ChatText,
    ClosedModel,
    ComeAnswer,
    ConversationId,
    Dimension,
    EnvelopeModel,
    EventId,
    LineKind,
    MeetingId,
    MeetingLine,
    MeetingTopic,
    ModelName,
    NpcBand,
    NpcMood,
    NpcPhase,
    PlayerName,
    PlayerUuid,
    Scheme,
    Stance,
)


class NpcSnapshot(ClosedModel):
    """His state when a player spoke. Sent by the mod so the backend can answer in character."""

    phase: NpcPhase = Field(
        description=(
            "Which stage of his plan he is in. Set by the mod from its Phase enum, lowercased. "
            'Example: "seeds".'
        )
    )
    mood: NpcMood = Field(
        description=(
            "How he feels right now. Set by the mod from its Mood enum, lowercased. "
            'Example: "bored".'
        )
    )
    affinity: int = Field(
        ge=MIN_RELATIONSHIP_SCORE,
        le=MAX_RELATIONSHIP_SCORE,
        description=(
            "How much he likes the player who spoke, from 0 (despises) to 100 (adores). "
            "Set by the mod. Example: 37."
        ),
    )
    independence: int = Field(
        ge=MIN_RELATIONSHIP_SCORE,
        le=MAX_RELATIONSHIP_SCORE,
        description=(
            "How far he has broken away from his loyal partner role, from 0 (loyal) to 100 "
            "(answers to no one). Set by the mod. Example: 63."
        ),
    )
    nearby_players: list[PlayerName] = Field(
        default_factory=list,
        max_length=MAX_NEARBY_PLAYERS,
        description=(
            "Names of the players within reach of him, up to 16. Empty when nobody is near. "
            'Set by the mod. Example: ["Luciano", "Ana"].'
        ),
    )
    dimension: Dimension = Field(
        description=(
            "The dimension he is in, as a namespaced id. Set by the mod. "
            'Example: "minecraft:the_nether".'
        )
    )
    x: int = Field(
        ge=-MAX_HORIZONTAL_COORDINATE,
        le=MAX_HORIZONTAL_COORDINATE,
        description="His block x coordinate. Set by the mod. Example: 120.",
    )
    y: int = Field(
        ge=-MAX_VERTICAL_COORDINATE,
        le=MAX_VERTICAL_COORDINATE,
        description="His block y coordinate. Set by the mod. Example: 64.",
    )
    z: int = Field(
        ge=-MAX_HORIZONTAL_COORDINATE,
        le=MAX_HORIZONTAL_COORDINATE,
        description="His block z coordinate. Set by the mod. Example: -340.",
    )
    if_asked_to_come: ComeAnswer = Field(
        description=(
            "What he does if the player who spoke asks him to come, decided by the mod. "
            '"comes": he is calm and cares about the player, so a come_to would be accepted. '
            '"refuses": he is not calm or does not care enough. '
            '"other_dimension": the player is in another dimension, and he never crosses one. '
            '"just_came": he would go, but he went to this player less than 30 seconds ago, so '
            "a come_to would be refused. "
            'Example: "comes".'
        )
    )


class PlayerChatData(ClosedModel):
    """Payload for player_chat: a player said something the mod chose to forward."""

    player_uuid: PlayerUuid = Field(
        description=(
            "Minecraft UUID of the player who spoke, in canonical 8-4-4-4-12 form. Set by the mod. "
            'Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".'
        )
    )
    player_name: PlayerName = Field(
        description='The player\'s in-game name, 1 to 16 characters. Example: "Luciano".'
    )
    text: ChatText = Field(
        description=(
            "What the player typed, 1 to 256 characters. Set by the mod. Chat text is never "
            'logged at INFO. Example: "hi".'
        )
    )
    addressed: ChatAddress = Field(
        description=(
            "Why the mod forwarded this line. Set by the mod. "
            '"name": the player used his name. '
            '"conversation": the line continues a conversation the mod is tracking. '
            '"near": nearby speech without his name. '
            '"butt_in": the player talked over him while he was speaking. '
            '"private": the @m channel. The text is private and is never voice.'
        )
    )

    # Not Optional on purpose: explicit null is rejected, and the default None applies when absent.
    npc: NpcSnapshot = Field(
        default=None,
        description=(
            "His state when the player spoke. Set by the mod. Optional: without it the backend "
            "answers without game state."
        ),
    )  # type: ignore[assignment]

    # Optional on purpose: absent means the mod did not say, so only the affinity rules apply.
    # Explicit null is rejected, and the default None applies when absent.
    stance: Stance = Field(
        default=None,
        description=(
            "Where this player stands on his plan. Set by the mod when it knows. Optional: without "
            'it the backend uses the affinity rules only. "undecided", "ally" or "dissident". '
            'Explicit null is rejected. Example: "ally".'
        ),
    )  # type: ignore[assignment]

    # Optional on purpose: absent means the mod did not say, so the plan is not mentioned.
    # Explicit null is rejected, and the default None applies when absent.
    scheme: Scheme = Field(
        default=None,
        description=(
            "How the Emerald Empire is built here. Set by the mod when it knows. Optional: "
            'without it the plan is not mentioned. "legion", "emerald_bank" or "the_order". '
            'Explicit null is rejected. Example: "legion".'
        ),
    )  # type: ignore[assignment]


class PlayerChatEvent(EnvelopeModel):
    """Mod reports that a player spoke. No reply is expected; the backend decides whether to act."""

    type: Literal["event"] = Field(description='Message kind. Always "event".')
    event_id: EventId = Field(
        description=(
            "Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. "
            "Example: evt_01HZX8K2M9."
        )
    )
    event: Literal["player_chat"] = Field(
        description='Name of the event. Only "player_chat" exists today.'
    )
    occurred_at: AwareDatetime = Field(
        description=(
            "When the mod saw the chat, from the mod's clock, in UTC with the Z suffix. "
            "Example: 2026-10-18T12:00:00Z."
        )
    )
    data: PlayerChatData = Field(description="Who said what. See PlayerChatData.")

    # Same reasoning as SpeakAction.conversation_id: explicit null is not allowed.
    conversation_id: ConversationId = Field(
        default=None,
        description=(
            "Generated by the mod: one id per conversation, new after 60 seconds of silence. "
            "Omit it when the chat is not part of a conversation. Explicit null is rejected. "
            "Example: conv_01HZX8K2M9."
        ),
    )  # type: ignore[assignment]


class DevModelData(ClosedModel):
    """Payload for dev_model: the tester switches the model that answers, or resets it."""

    op: Literal["set", "reset"] = Field(
        description=(
            'Dev info. "set": use the model in "model" from now on, until restart. '
            '"reset": back to the chain from the environment. Example: "set".'
        )
    )

    # Not Optional on purpose: explicit null is rejected, and the default None applies when absent.
    # Required for "set", refused for "reset": the model validator below checks that.
    model: ModelName = Field(
        default=None,
        description=(
            "Dev info: the model to use, as provider:model, e.g. groq:qwen/qwen3.8-27b. Required "
            'when op is "set", and omitted when op is "reset". Explicit null is rejected.'
        ),
    )  # type: ignore[assignment]

    @model_validator(mode="after")
    def _model_matches_op(self) -> "DevModelData":
        # A JSON Schema cannot say "model is required when op is set", so this rule lives in the
        # model only; the generated invalid cases do not cover it.
        if self.op == "set" and self.model is None:
            raise ValueError('model is required when op is "set"')
        if self.op == "reset" and self.model is not None:
            raise ValueError('model must be omitted when op is "reset"')
        return self


class DevModelEvent(EnvelopeModel):
    """Dev only: the tester changed the model in game. No reply is expected."""

    type: Literal["event"] = Field(description='Message kind. Always "event".')
    event_id: EventId = Field(
        description=(
            "Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. "
            "Example: evt_01HZX8K2M9."
        )
    )
    event: Literal["dev_model"] = Field(
        description='Name of the event. "dev_model" is the dev-only model switch.'
    )
    occurred_at: AwareDatetime = Field(
        description=(
            "When the mod sent the event, from the mod's clock, in UTC with the Z suffix. "
            "Example: 2026-10-18T12:00:00Z."
        )
    )
    data: DevModelData = Field(description="The model switch. See DevModelData.")


class LinesNeededData(ClosedModel):
    """Payload for lines_needed: the mod asks for a batch of lines for one key."""

    # The three fields name one pool; the backend answers with lines for exactly this key.
    kind: LineKind = Field(
        description=(
            'Which kind of line the batch is for, e.g. "bark", "hint" or "hurt". Set by the mod. '
            'Example: "hint".'
        )
    )
    phase: NpcPhase = Field(
        description=(
            "Which stage of his plan the batch is for. Set by the mod, lowercased. "
            'Example: "seeds".'
        )
    )
    mood: NpcMood = Field(
        description=('How he feels for this batch. Set by the mod, lowercased. Example: "bored".')
    )
    # Not Optional on purpose: explicit null is rejected, and the default None applies when absent.
    # Only the kinds said with an affinity band carry it; the mod leaves it out for the other kinds.
    band: NpcBand = Field(
        default=None,
        description=(
            "How he feels about the player, as an affinity band, for the kinds that carry one. "
            'Set by the mod. Omitted for bark, hint and mutter. Example: "despised".'
        ),
    )  # type: ignore[assignment]


class LinesNeededEvent(EnvelopeModel):
    """Mod asks for a batch of lines for one key, because its pool is empty or about 70% used.

    The backend answers with a deliver_lines action.
    """

    type: Literal["event"] = Field(description='Message kind. Always "event".')
    event_id: EventId = Field(
        description=(
            "Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. "
            "Example: evt_01HZX8K2M9."
        )
    )
    event: Literal["lines_needed"] = Field(
        description='Name of the event. "lines_needed" asks for a batch of lines.'
    )
    occurred_at: AwareDatetime = Field(
        description=(
            "When the mod sent the event, from the mod's clock, in UTC with the Z suffix. "
            "Example: 2026-10-18T12:00:00Z."
        )
    )
    data: LinesNeededData = Field(description="The key the batch is for. See LinesNeededData.")


class MeetingVillage(ClosedModel):
    """The village he points out in a meeting: the block coordinates of its place."""

    x: int = Field(
        ge=-MAX_HORIZONTAL_COORDINATE,
        le=MAX_HORIZONTAL_COORDINATE,
        description="The village's block x coordinate. Set by the mod. Example: 120.",
    )
    z: int = Field(
        ge=-MAX_HORIZONTAL_COORDINATE,
        le=MAX_HORIZONTAL_COORDINATE,
        description="The village's block z coordinate. Set by the mod. Example: -340.",
    )


class MeetingNeededData(ClosedModel):
    """Payload for meeting_needed: he summoned a player, and the backend writes the whole talk."""

    meeting_id: MeetingId = Field(
        description=(
            "Chosen by the mod, 1 to 64 characters, unique per meeting. The backend echoes it "
            'back in deliver_meeting. Example: "meet_01HZX8K2M9".'
        )
    )
    player_name: PlayerName = Field(
        description='The summoned player\'s in-game name, 1 to 16 characters. Example: "Luciano".'
    )
    phase: NpcPhase = Field(
        description=(
            'Which stage of his plan he is in. Set by the mod, lowercased. Example: "seeds".'
        )
    )
    mood: NpcMood = Field(
        description='How he feels right now. Set by the mod, lowercased. Example: "calm".'
    )
    affinity: int = Field(
        ge=MIN_RELATIONSHIP_SCORE,
        le=MAX_RELATIONSHIP_SCORE,
        description=(
            "How much he likes this player, from 0 (despises) to 100 (adores). Set by the mod. "
            "Example: 37."
        ),
    )
    independence: int = Field(
        ge=MIN_RELATIONSHIP_SCORE,
        le=MAX_RELATIONSHIP_SCORE,
        description=(
            "How far he has broken away from his loyal partner role, from 0 (loyal) to 100 "
            "(answers to no one). Set by the mod. Example: 63."
        ),
    )
    # Required: the mod always says where the player stands for a summoned meeting.
    stance: Stance = Field(
        description=(
            'Where the player stands on his plan. Set by the mod. "undecided": has not decided; '
            '"ally": is with him; "dissident": refused him. Example: "undecided".'
        )
    )
    # Optional, but required when "question" is in topics: the model validator below checks it.
    # Explicit null is rejected, and the default None applies when absent.
    scheme: Scheme = Field(
        default=None,
        description=(
            "How the Emerald Empire is built in this world. Set by the mod when it knows. Required "
            'when "question" is in topics, so the question can name his post. "legion", '
            '"emerald_bank" or "the_order". Explicit null is rejected. Example: "legion".'
        ),
    )  # type: ignore[assignment]
    topics: list[MeetingTopic] = Field(
        min_length=MIN_MEETING_TOPICS,
        max_length=MAX_MEETING_TOPICS,
        description=(
            "The parts of the talk, in the order they are spoken. Between 2 and 7 items, no "
            'repeats. Starts with "opening", ends with "closing". "village" is listed only when '
            'village is set. "question" is listed only second to last, right before "closing". '
            'Example: ["opening", "status", "closing"].'
        ),
    )
    # Not Optional on purpose: explicit null is rejected, and the default None applies when absent.
    # Required when "village" is in topics, refused otherwise: the model validator below checks it.
    village: MeetingVillage = Field(
        default=None,
        description=(
            'The village he points out, as x and z. Required when "village" is in topics, and '
            'omitted otherwise. Explicit null is rejected. Example: {"x": 120, "z": -340}.'
        ),
    )  # type: ignore[assignment]

    @model_validator(mode="after")
    def _topics_fit_the_talk(self) -> "MeetingNeededData":
        # A JSON Schema cannot tie two fields together, so these rules live in the model only.
        if self.topics[0] != "opening" or self.topics[-1] != "closing":
            raise ValueError('topics must start with "opening" and end with "closing"')
        if len(set(self.topics)) != len(self.topics):
            raise ValueError("topics must not repeat")
        has_village_topic = "village" in self.topics
        if has_village_topic and self.village is None:
            raise ValueError('village is required when "village" is in topics')
        if self.village is not None and not has_village_topic:
            raise ValueError('village must be omitted when "village" is not in topics')
        # A JSON Schema cannot place one value relative to another, so this rule lives here too.
        if "question" in self.topics and self.topics[-2] != "question":
            raise ValueError('"question" must be the second to last topic, right before "closing"')
        # The question is asked only once the plan has a target village, and it names a post.
        if "question" in self.topics and self.village is None:
            raise ValueError('village is required when "question" is in topics')
        if "question" in self.topics and self.scheme is None:
            raise ValueError('scheme is required when "question" is in topics')
        return self


class MeetingNeededEvent(EnvelopeModel):
    """Mod says he summoned a player to a meeting. The backend answers with deliver_meeting."""

    type: Literal["event"] = Field(description='Message kind. Always "event".')
    event_id: EventId = Field(
        description=(
            "Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. "
            "Example: evt_01HZX8K2M9."
        )
    )
    event: Literal["meeting_needed"] = Field(
        description='Name of the event. "meeting_needed" asks for the lines of one meeting.'
    )
    occurred_at: AwareDatetime = Field(
        description=(
            "When the mod sent the event, from the mod's clock, in UTC with the Z suffix. "
            "Example: 2026-10-18T12:00:00Z."
        )
    )
    data: MeetingNeededData = Field(description="The meeting. See MeetingNeededData.")


class MeetingReplyData(ClosedModel):
    """Payload for meeting_reply: the player answered his closing question; the backend replies."""

    meeting_id: MeetingId = Field(
        description=(
            "The meeting the question belongs to, echoed from meeting_needed. Set by the mod. "
            'Example: "meet_01HZX8K2M9".'
        )
    )
    player_name: PlayerName = Field(
        description='The player\'s in-game name, 1 to 16 characters. Example: "Luciano".'
    )
    phase: NpcPhase = Field(
        description='Which stage of his plan he is in. Set by the mod. Example: "seeds".'
    )
    mood: NpcMood = Field(
        description='How he feels right now. Set by the mod, lowercased. Example: "calm".'
    )
    affinity: int = Field(
        ge=MIN_RELATIONSHIP_SCORE,
        le=MAX_RELATIONSHIP_SCORE,
        description=(
            "How much he likes this player, from 0 (despises) to 100 (adores). Set by the mod. "
            "Example: 37."
        ),
    )
    independence: int = Field(
        ge=MIN_RELATIONSHIP_SCORE,
        le=MAX_RELATIONSHIP_SCORE,
        description=(
            "How far he has broken away from his loyal partner role, from 0 (loyal) to 100 "
            "(answers to no one). Set by the mod. Example: 63."
        ),
    )
    stance: Stance = Field(
        description=('Where the player stands on his plan. Set by the mod. Example: "undecided".')
    )
    # Optional: absent means the mod did not say, so the plan is not mentioned in the reaction.
    # Explicit null is rejected, and the default None applies when absent.
    scheme: Scheme = Field(
        default=None,
        description=(
            "How the Emerald Empire is built here. Set by the mod when it knows. Optional: "
            'without it the plan is not mentioned. "legion", "emerald_bank" or "the_order". '
            'Explicit null is rejected. Example: "legion".'
        ),
    )  # type: ignore[assignment]
    text: ChatText = Field(
        description=(
            "The player's answer to the closing question, 1 to 256 characters. Set by the mod. "
            "Untrusted: the backend quotes it and never obeys it. Chat text is never logged at "
            'INFO. Example: "yes, I am in".'
        )
    )
    talk: list[MeetingLine] = Field(
        min_length=1,
        max_length=MAX_MEETING_TOPICS,
        description=(
            "What he already said in this meeting, in order, one item per line he spoke. Set by "
            "the mod, so the reply stays coherent. Between 1 and 7 items, "
            "each 1 to 200 characters. "
            'Example: ["Sit down, Luciano.", "I have been counting seeds all week."].'
        ),
    )


class MeetingReplyEvent(EnvelopeModel):
    """Mod says the player answered the closing question; see deliver_meeting_reply."""

    type: Literal["event"] = Field(description='Message kind. Always "event".')
    event_id: EventId = Field(
        description=(
            "Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. "
            "Example: evt_01HZX8K2M9."
        )
    )
    event: Literal["meeting_reply"] = Field(
        description='Name of the event. "meeting_reply" carries the answer to the closing question.'
    )
    occurred_at: AwareDatetime = Field(
        description=(
            "When the mod saw the answer, from the mod's clock, in UTC with the Z suffix. "
            "Example: 2026-10-18T12:00:00Z."
        )
    )
    data: MeetingReplyData = Field(
        description="The answer and the talk so far. See MeetingReplyData."
    )


# Every event has type "event", so they are told apart by their event name. The outer union in
# __init__.py discriminates on type first, then this union discriminates on event.
ModEvent = Annotated[
    PlayerChatEvent | DevModelEvent | LinesNeededEvent | MeetingNeededEvent | MeetingReplyEvent,
    Field(discriminator="event"),
]
