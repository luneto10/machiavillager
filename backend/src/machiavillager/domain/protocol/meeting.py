"""The meeting messages: meeting_needed and meeting_reply from the mod, and deliver_meeting and
deliver_meeting_reply from the backend.

They live together because they share the meeting id and the talk. The unions in events.py and
actions.py list them, and so does the Message union in __init__.py.
"""

from typing import Literal

from pydantic import AwareDatetime, Field, model_validator

from machiavillager.domain.protocol.common import (
    MAX_DEBT_AMOUNT,
    MAX_MEETING_TOPICS,
    MIN_DEBT_AMOUNT,
    MIN_MEETING_TOPICS,
    ActionEnvelope,
    ChatText,
    ClosedModel,
    EventEnvelope,
    HorizontalCoordinate,
    ItemId,
    MeetingFormat,
    MeetingId,
    MeetingLine,
    MeetingTopic,
    NpcMood,
    NpcPhase,
    PlayerLedger,
    PlayerName,
    PlayerUuid,
    RelationshipScore,
    ReplyAnswer,
    Scheme,
    Side,
    Stance,
    TimeoutMs,
    occurred_at_field,
    timeout_ms_field,
)


class MeetingVillage(ClosedModel):
    """The village he points out in a meeting: the block coordinates of its place."""

    x: HorizontalCoordinate = Field(
        description="The village's block x coordinate. Set by the mod. Example: 120.",
    )
    z: HorizontalCoordinate = Field(
        description="The village's block z coordinate. Set by the mod. Example: -340.",
    )


class MeetingDebt(ClosedModel):
    """What the player owes him: the item, the amount in total, and the amount already paid."""

    item: ItemId = Field(description='The item owed. Set by the mod. Example: "minecraft:bread".')
    owed: int = Field(
        ge=MIN_DEBT_AMOUNT,
        le=MAX_DEBT_AMOUNT,
        description="The amount of the item owed in total, set by the mod. Example: 10.",
    )
    paid: int = Field(
        ge=0,
        le=MAX_DEBT_AMOUNT,
        description="The amount the player already paid toward it. Set by the mod. Example: 4.",
    )


class MeetingAsk(ClosedModel):
    """A new request the talk asks for: the item and the amount. The backend sets the deadline."""

    item: ItemId = Field(
        description='The item asked for. Set by the mod. Example: "minecraft:bread".'
    )
    amount: int = Field(
        ge=MIN_DEBT_AMOUNT,
        le=MAX_DEBT_AMOUNT,
        description="How many of the item, set by the mod. Example: 10.",
    )


class MeetingLastRequest(ClosedModel):
    """The outcome of the player's last request, which the talk may bring up once."""

    item: ItemId = Field(
        description='The item of that request. Set by the mod. Example: "minecraft:bread".'
    )
    outcome: Literal["failed", "delivered"] = Field(
        description=(
            '"failed": it ran out unpaid. "delivered": it was paid off. Set by the mod. '
            'Example: "failed".'
        ),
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
    # Optional: absent means the mod did not say, so the talk keeps no shared history.
    # Explicit null is rejected, and the default None applies when absent.
    player_uuid: PlayerUuid = Field(
        default=None,
        description=(
            "Minecraft UUID of the player, canonical 8-4-4-4-12 form. Set by the mod. Optional: "
            "without it the talk is not kept with the chat. Explicit null is rejected. "
            'Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".'
        ),
    )  # type: ignore[assignment]
    phase: NpcPhase = Field(
        description=(
            'Which stage of his plan he is in. Set by the mod, lowercased. Example: "seeds".'
        )
    )
    mood: NpcMood = Field(
        description='How he feels right now. Set by the mod, lowercased. Example: "calm".'
    )
    affinity: RelationshipScore = Field(
        description=(
            "How much he likes this player, from 0 (despises) to 100 (adores). Set by the mod. "
            "Example: 37."
        ),
    )
    independence: RelationshipScore = Field(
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
            "The parts of the talk, in the order they are spoken. Between 2 and 8 items, no "
            'repeats. Starts with "opening", ends with "closing". "village" is listed only when '
            'village is set. "gossip" is listed only when gossip_about is set. "question" is '
            'listed only second to last, right before "closing". '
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
    # Not Optional on purpose: explicit null is rejected, and the default None applies when absent.
    # Required when "gossip" is in topics, refused otherwise: the model validator below checks it.
    gossip_about: PlayerName = Field(
        default=None,
        description=(
            'The player he talks badly about, by name. Required when "gossip" is in topics, and '
            'omitted otherwise. Explicit null is rejected. Example: "Ana".'
        ),
    )  # type: ignore[assignment]
    # Not Optional on purpose: explicit null is rejected. Required when "debt" is in topics, refused
    # otherwise: the model validator below checks it.
    debt: MeetingDebt = Field(
        default=None,
        description=(
            'What the player owes him. Required when "debt" is in topics, and omitted otherwise. '
            'Explicit null is rejected. Example: {"owed": 12, "paid": 4}.'
        ),
    )  # type: ignore[assignment]
    # Not Optional on purpose: explicit null is rejected. Required when "request" is in topics,
    # refused otherwise: the model validator below checks it.
    request: MeetingAsk = Field(
        default=None,
        description=(
            'The new request he asks for. Required when "request" is in topics, and omitted '
            "otherwise. "
            'Explicit null is rejected. Example: {"item": "bread", "amount": 10}.'
        ),
    )  # type: ignore[assignment]
    # Optional: the outcome of the player's last request, which the talk may bring up.
    # Explicit null is rejected.
    last_request: MeetingLastRequest = Field(
        default=None,
        description=(
            "The outcome of the player's last request, set when it ended since the last meeting. "
            "Omitted when there is none. Explicit null is rejected. "
            'Example: {"item": "bread", "outcome": "failed"}.'
        ),
    )  # type: ignore[assignment]

    # Optional: what he has counted about the player, which the talk may use.
    # Explicit null is rejected.
    ledger: PlayerLedger = Field(
        default=None,
        description=(
            "What he has counted about this player. Set by the mod when it has a ledger of them. "
            "Optional: without it the talk says nothing of the record. Explicit null is rejected. "
            'Example: {"killed_him": 3, "gifts": 2, "requests_delivered": 0, "requests_failed": 1, '
            '"player_deaths": 0, "days_since_first_met": 12, "days_since_last_seen": 1}.'
        ),
    )  # type: ignore[assignment]

    # Optional: the side the player stands on, and the player who holds the Scepter, if any.
    # Explicit null is rejected.
    side: Side = Field(
        default=None,
        description=(
            'The side the player stands on in the empire, from what they did: "loyal", '
            '"neutral" or "resistance". Set by the mod. Optional: without it the talk assumes '
            'nothing about it. Explicit null is rejected. Example: "resistance".'
        ),
    )  # type: ignore[assignment]
    ruler: PlayerName = Field(
        default=None,
        description=(
            "The in-game name of the player who holds the Scepter and rules in his place. Set by "
            "the mod. Omitted when he rules himself. Explicit null is rejected. "
            'Example: "Luciano".'
        ),
    )  # type: ignore[assignment]
    format: MeetingFormat = Field(
        default="balance",
        description=(
            "The shape of this meeting, picked by the mod. The topics already follow it; the "
            'format tells the model the tone. Example: "confession".'
        ),
    )
    traitor: bool = Field(
        default=False,
        description=(
            "True when the player acts for the empire (their side is loyal by their deeds) but "
            "answered against his plan, so he confronts them as a traitor. Set by the mod. "
            "Omitted when false."
        ),
    )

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
        has_gossip_topic = "gossip" in self.topics
        if has_gossip_topic and self.gossip_about is None:
            raise ValueError('gossip_about is required when "gossip" is in topics')
        if self.gossip_about is not None and not has_gossip_topic:
            raise ValueError('gossip_about must be omitted when "gossip" is not in topics')
        has_debt_topic = "debt" in self.topics
        if has_debt_topic and self.debt is None:
            raise ValueError('debt is required when "debt" is in topics')
        if self.debt is not None and not has_debt_topic:
            raise ValueError('debt must be omitted when "debt" is not in topics')
        if self.debt is not None and self.debt.paid >= self.debt.owed:
            raise ValueError("debt must still have an amount owed")
        has_request_topic = "request" in self.topics
        if has_request_topic and self.request is None:
            raise ValueError('request is required when "request" is in topics')
        if self.request is not None and not has_request_topic:
            raise ValueError('request must be omitted when "request" is not in topics')
        # One open request per player: no new request while an old one is still owed.
        if has_request_topic and has_debt_topic:
            raise ValueError('"request" and "debt" cannot be in topics together')
        # A JSON Schema cannot place one value relative to another, so this rule lives here too.
        if "question" in self.topics and self.topics[-2] != "question":
            raise ValueError('"question" must be the second to last topic, right before "closing"')
        # The question is asked only once the plan has a target village, and it names a post.
        if "question" in self.topics and self.village is None:
            raise ValueError('village is required when "question" is in topics')
        if "question" in self.topics and self.scheme is None:
            raise ValueError('scheme is required when "question" is in topics')
        return self


class MeetingNeededEvent(EventEnvelope):
    """Mod says he summoned a player to a meeting. The backend answers with deliver_meeting."""

    event: Literal["meeting_needed"] = Field(
        description='Name of the event. "meeting_needed" asks for the lines of one meeting.'
    )
    occurred_at: AwareDatetime = occurred_at_field("sent the event")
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
    # Optional: absent means the mod did not say, so the talk keeps no shared history.
    # Explicit null is rejected, and the default None applies when absent.
    player_uuid: PlayerUuid = Field(
        default=None,
        description=(
            "Minecraft UUID of the player, canonical 8-4-4-4-12 form. Set by the mod. Optional: "
            "without it the talk is not kept with the chat. Explicit null is rejected. "
            'Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".'
        ),
    )  # type: ignore[assignment]
    phase: NpcPhase = Field(
        description='Which stage of his plan he is in. Set by the mod. Example: "seeds".'
    )
    mood: NpcMood = Field(
        description='How he feels right now. Set by the mod, lowercased. Example: "calm".'
    )
    affinity: RelationshipScore = Field(
        description=(
            "How much he likes this player, from 0 (despises) to 100 (adores). Set by the mod. "
            "Example: 37."
        ),
    )
    independence: RelationshipScore = Field(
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
    open: bool = Field(
        default=False,
        description=(
            "True when the player spoke in the open floor of a meeting that asked no question: "
            "the reply is a free exchange, not the end of the talk. Set by the mod. Optional: "
            "absent means the closing question. Example: true."
        ),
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


class MeetingReplyEvent(EventEnvelope):
    """Mod says the player answered the closing question; see deliver_meeting_reply."""

    event: Literal["meeting_reply"] = Field(
        description='Name of the event. "meeting_reply" carries the answer to the closing question.'
    )
    occurred_at: AwareDatetime = occurred_at_field("saw the answer")
    data: MeetingReplyData = Field(
        description="The answer and the talk so far. See MeetingReplyData."
    )


class DeliverMeetingArgs(ClosedModel):
    """Arguments for deliver_meeting: the meeting it answers and its lines, one per topic."""

    meeting_id: MeetingId = Field(
        description=(
            "The meeting this talk is for, echoed from the meeting_needed event. Set from that "
            'event. Example: "meet_01HZX8K2M9".'
        )
    )
    # The count matches the topics of the event; the backend checks that, the contract cannot.
    lines: list[MeetingLine] = Field(
        min_length=MIN_MEETING_TOPICS,
        max_length=MAX_MEETING_TOPICS,
        description=(
            "The talk, one line per topic of the meeting, in the same order as the topics. "
            "Between 2 and 7 lines, each between 1 and 200 characters. "
            'Example: ["Sit down, Luciano.", "I have been counting seeds all week."].'
        ),
    )


class DeliverMeetingAction(ActionEnvelope):
    """Backend delivers the whole talk of one meeting. The mod checks it and may reject it."""

    action: Literal["deliver_meeting"] = Field(
        description=(
            'Name of the allowlisted action. "deliver_meeting" gives the lines of one meeting; '
            "the mod speaks them in order instead of the pools."
        )
    )
    args: DeliverMeetingArgs = Field(
        description="Arguments for deliver_meeting. See DeliverMeetingArgs."
    )
    timeout_ms: TimeoutMs = timeout_ms_field()


class DeliverMeetingReplyArgs(ClosedModel):
    """Arguments for deliver_meeting_reply: the meeting, the answer, and his last line."""

    meeting_id: MeetingId = Field(
        description=(
            "The meeting this reply is for, echoed from the meeting_reply event. Set from that "
            'event. Example: "meet_01HZX8K2M9".'
        )
    )
    # The backend only classifies the answer. The mod alone decides what that changes.
    answer: ReplyAnswer = Field(
        description=(
            '"agree": a clear yes. "refuse": a clear no or hostile. "unsure": a question, a joke, '
            'off topic or ambiguous. Set by the backend. Example: "agree".'
        )
    )
    # Only an open talk reads it: true ends it after this line, false leaves the floor open.
    end: bool = Field(
        default=False,
        description=(
            "True when he is done with an open talk, so the line is his farewell and the floor "
            "closes after it. False keeps the floor open. Set by the backend. Example: false."
        ),
    )
    # Replaces the closing line: his reaction and his farewell in one line.
    line: MeetingLine = Field(
        description=(
            "What he says in reaction to the answer, and his farewell, as one spoken line of 1 to "
            '200 characters. Set by the backend. Example: "Good. Then keep up, do not be late.".'
        )
    )


class DeliverMeetingReplyAction(ActionEnvelope):
    """Backend answers the player's reply to the closing question with one ending line."""

    action: Literal["deliver_meeting_reply"] = Field(
        description=(
            'Name of the allowlisted action. "deliver_meeting_reply" gives the line that replaces '
            "the closing line of the meeting; the mod speaks it and ends the talk."
        )
    )
    args: DeliverMeetingReplyArgs = Field(
        description="Arguments for deliver_meeting_reply. See DeliverMeetingReplyArgs."
    )
    timeout_ms: TimeoutMs = timeout_ms_field()
