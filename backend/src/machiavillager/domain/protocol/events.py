"""Events the mod reports to the backend: player_chat, dev_model, lines_needed and game_event. The
meeting events are in meeting.py.

New events go in this file, then add them to the ModEvent union below and to the Message union in
__init__.py.
"""

from typing import Annotated, Final, Literal

from pydantic import AwareDatetime, Field, model_validator

from machiavillager.domain.protocol.common import (
    MAX_DEBT_AMOUNT,
    MAX_NEARBY_PLAYERS,
    MAX_WITNESSED_COUNT,
    MIN_DEBT_AMOUNT,
    ChatAddress,
    ChatText,
    ClosedModel,
    ComeAnswer,
    ConversationId,
    Dimension,
    EventEnvelope,
    HorizontalCoordinate,
    ItemId,
    LanguageTag,
    LineKind,
    ModelName,
    NpcBand,
    NpcMood,
    NpcPhase,
    NpcSituation,
    PlayerLedger,
    PlayerName,
    PlayerUuid,
    ProfanityLevel,
    RelationshipScore,
    Scheme,
    Stance,
    VerticalCoordinate,
    occurred_at_field,
)
from machiavillager.domain.protocol.meeting import MeetingNeededEvent, MeetingReplyEvent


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
    affinity: RelationshipScore = Field(
        description=(
            "How much he likes the player who spoke, from 0 (despises) to 100 (adores). "
            "Set by the mod. Example: 37."
        ),
    )
    independence: RelationshipScore = Field(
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
    x: HorizontalCoordinate = Field(
        description="His block x coordinate. Set by the mod. Example: 120.",
    )
    y: VerticalCoordinate = Field(
        description="His block y coordinate. Set by the mod. Example: 64.",
    )
    z: HorizontalCoordinate = Field(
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
    insults_opt_out: bool = Field(
        default=False,
        description=(
            "Whether the player who spoke asked him not to insult them, with the mod's insults "
            "command. Set by the mod; absent means false. Example: true."
        ),
    )
    # Optional: absent means the mod did not say the day, so a request shows no time left.
    # Explicit null is rejected, and the default None applies when absent.
    day: int = Field(
        default=None,
        ge=0,
        description=(
            "The Minecraft day he is in, counted from the overworld day time. Set by the mod. "
            "Optional: without it the backend does not say when a request is due. Example: 4."
        ),
    )  # type: ignore[assignment]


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

    # Optional on purpose: absent means the mod did not say when the player answered.
    # Explicit null is rejected, and the default None applies when absent.
    stance_minutes_ago: int = Field(
        default=None,
        ge=0,
        description=(
            "Minutes since this player last answered his proposal. Set by the mod, and only sent "
            "with stance. Optional: without it the backend does not say when. Explicit null is "
            "rejected. Example: 12."
        ),
    )  # type: ignore[assignment]

    # Optional on purpose: absent means the mod has no ledger of this player yet.
    # Explicit null is rejected, and the default None applies when absent.
    ledger: PlayerLedger = Field(
        default=None,
        description=(
            "What he has counted about this player. Set by the mod when it has a ledger of them. "
            "Optional: without it the backend says nothing of the record. "
            "Explicit null is rejected. "
            'Example: {"killed_him": 3, "gifts": 2, "requests_delivered": 0, "requests_failed": 1, '
            '"player_deaths": 0, "days_since_first_met": 12, "days_since_last_seen": 1}.'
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


class PlayerChatEvent(EventEnvelope):
    """Mod reports that a player spoke. No reply is expected; the backend decides whether to act."""

    event: Literal["player_chat"] = Field(
        description='Name of the event. Only "player_chat" exists today.'
    )
    occurred_at: AwareDatetime = occurred_at_field("saw the chat")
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


class DevModelEvent(EventEnvelope):
    """Dev only: the tester changed the model in game. No reply is expected."""

    event: Literal["dev_model"] = Field(
        description='Name of the event. "dev_model" is the dev-only model switch.'
    )
    occurred_at: AwareDatetime = occurred_at_field("sent the event")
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
            'Set by the mod. Omitted for mutter. Example: "despised".'
        ),
    )  # type: ignore[assignment]
    situation: NpcSituation | None = Field(
        default=None,
        description=(
            "The world around him when he mutters. Only for mutter; omitted when none. "
            'Example: "rain".'
        ),
    )

    @model_validator(mode="after")
    def _situation_fits_the_kind(self) -> "LinesNeededData":
        # Imported here: line_kinds imports this package, so a top-level import would be circular.
        from machiavillager.domain.line_kinds import check_situation

        check_situation(self.kind, self.band, self.situation)
        return self


class LinesNeededEvent(EventEnvelope):
    """Mod asks for a batch of lines for one key, because its pool is empty or about 70% used.

    The backend answers with a deliver_lines action.
    """

    event: Literal["lines_needed"] = Field(
        description='Name of the event. "lines_needed" asks for a batch of lines.'
    )
    occurred_at: AwareDatetime = occurred_at_field("sent the event")
    data: LinesNeededData = Field(description="The key the batch is for. See LinesNeededData.")


# The kinds he saw happen; each carries how many, and the others never do.
WITNESSED_KINDS: Final = frozenset({"villager_killed", "iron_golem_killed", "blocks_broken"})


class GameEventData(ClosedModel):
    """Payload for game_event: something really happened to him in the game, with a player."""

    player_uuid: PlayerUuid = Field(
        description=(
            "Minecraft UUID of the player involved, in canonical 8-4-4-4-12 form. Set by the mod. "
            'Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".'
        )
    )
    player_name: PlayerName = Field(
        description='The player\'s in-game name, 1 to 16 characters. Example: "Luciano".'
    )
    kind: Literal[
        "hit",
        "player_died",
        "killed_him",
        "gave_gift",
        "paid_debt",
        "debt_overdue",
        "villager_killed",
        "iron_golem_killed",
        "blocks_broken",
        "took_scepter",
        "lost_scepter",
        "traitor_exposed",
    ] = Field(
        description=(
            'What happened. "hit": the player hit him. "player_died": the player died. '
            '"killed_him": the player killed him. "gave_gift": the player gave him a pumpkin '
            'pie he accepted. "paid_debt": the player paid part or all of a debt. '
            '"debt_overdue": the debt ran out unpaid. "villager_killed": the player killed a '
            'villager he saw. "iron_golem_killed": the player killed an iron golem he saw. '
            '"blocks_broken": the player broke blocks close to him, counted in one window. '
            '"took_scepter": the player seized the Scepter and rules the empire in his place. '
            '"lost_scepter": the player lost it again. '
            '"traitor_exposed": a loyal player was found out and told so. '
            'The backend writes the sentence from this; the mod sends no text. Example: "hit".'
        )
    )
    # Only the witnessed kinds carry this; the rules are in the validator below.
    count: int | None = Field(
        default=None,
        ge=1,
        le=MAX_WITNESSED_COUNT,
        description=(
            'How many he saw. Required for "villager_killed" and "iron_golem_killed" (1 each) and '
            'for "blocks_broken" (the blocks in one window), omitted otherwise. Explicit null is '
            "rejected. Example: 24."
        ),
    )  # type: ignore[assignment]
    # Only the debt kinds carry these; the rules are in the validator below.
    item: ItemId | None = Field(
        default=None,
        description=(
            'The item of the debt. Required for "paid_debt" and "debt_overdue", omitted otherwise. '
            'Explicit null is rejected. Example: "minecraft:bread".'
        ),
    )  # type: ignore[assignment]
    goal_id: int | None = Field(
        default=None,
        ge=1,
        description=(
            'The id of the debt goal, as the backend gave it. Required for "paid_debt" and '
            '"debt_overdue", omitted otherwise. Explicit null is rejected. Example: 3.'
        ),
    )  # type: ignore[assignment]
    amount: int | None = Field(
        default=None,
        ge=MIN_DEBT_AMOUNT,
        le=MAX_DEBT_AMOUNT,
        description=(
            'Amount the player paid just now. Required for "paid_debt", omitted otherwise. '
            "Explicit null is rejected. Example: 5."
        ),
    )  # type: ignore[assignment]
    remaining: int | None = Field(
        default=None,
        ge=0,
        le=MAX_DEBT_AMOUNT,
        description=(
            'Amount still owed after this event. Required for "paid_debt" (0 when paid off) and '
            '"debt_overdue" (above 0), omitted otherwise. Explicit null is rejected. Example: 7.'
        ),
    )  # type: ignore[assignment]

    @model_validator(mode="after")
    def _debt_fields_fit_the_kind(self) -> "GameEventData":
        # A JSON Schema cannot tie the kind to these fields, so the rule lives here too.
        is_debt = self.kind in ("paid_debt", "debt_overdue")
        if is_debt and (self.goal_id is None or self.item is None):
            raise ValueError(f"goal_id and item are required for {self.kind}")
        if not is_debt and (
            self.goal_id is not None
            or self.item is not None
            or self.amount is not None
            or self.remaining is not None
        ):
            raise ValueError("goal_id, item, amount and remaining are only for debt events")
        if self.kind == "paid_debt" and (self.amount is None or self.remaining is None):
            raise ValueError("amount and remaining are required for paid_debt")
        if self.kind == "debt_overdue" and (self.remaining is None or self.remaining < 1):
            raise ValueError("remaining must be above 0 for debt_overdue")
        if self.kind == "debt_overdue" and self.amount is not None:
            raise ValueError("amount is only for paid_debt")
        return self

    @model_validator(mode="after")
    def _count_fits_the_kind(self) -> "GameEventData":
        # Only what he saw carries a count; a JSON Schema cannot tie the two, so it lives here.
        is_witnessed = self.kind in WITNESSED_KINDS
        if is_witnessed and self.count is None:
            raise ValueError(f"count is required for {self.kind}")
        if not is_witnessed and self.count is not None:
            raise ValueError("count is only for witnessed kinds")
        return self


class GameEventEvent(EventEnvelope):
    """Mod reports something that happened to him in the game. No reply is expected."""

    event: Literal["game_event"] = Field(
        description='Name of the event. "game_event" reports something that happened in the game.'
    )
    occurred_at: AwareDatetime = occurred_at_field("saw it happen")
    data: GameEventData = Field(description="What happened and to whom. See GameEventData.")


class SettingsChangedData(ClosedModel):
    """Payload for settings_changed: the player changed the language in the mod's settings."""

    language: LanguageTag = Field(
        description=(
            "The language he speaks in this game, as the player chose it in the mod's settings. "
            'Example: "en".'
        )
    )
    profanity: ProfanityLevel = Field(
        description=(
            "How crude he is, as the player chose it in the mod's settings: off, mild or full. "
            'Example: "mild".'
        )
    )


class SettingsChangedEvent(EventEnvelope):
    """Mod reports a setting the player changed while connected. No reply is expected."""

    event: Literal["settings_changed"] = Field(
        description='Name of the event. "settings_changed" reports a changed setting.'
    )
    occurred_at: AwareDatetime = occurred_at_field("sent the event")
    data: SettingsChangedData = Field(description="The new settings. See SettingsChangedData.")


class MemoryWipedData(ClosedModel):
    """Payload for memory_wiped: nothing. The operator erased his memory of this world."""


class MemoryWipedEvent(EventEnvelope):
    """Mod reports that the operator erased his memory of this world. No reply is expected."""

    event: Literal["memory_wiped"] = Field(
        description='Name of the event. "memory_wiped" reports that his memory was erased.'
    )
    occurred_at: AwareDatetime = occurred_at_field("erased his memory")
    data: MemoryWipedData = Field(description="Empty: nothing is carried. See MemoryWipedData.")


class SoldierRecruitedData(ClosedModel):
    """Payload for soldier_recruited: a villager just became a soldier and has no name yet."""

    soldier_uuid: PlayerUuid = Field(
        description=(
            "Minecraft UUID of the new soldier, in canonical 8-4-4-4-12 form. Set by the mod. "
            'Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".'
        )
    )
    rank: Literal["worker", "soldier", "secret_police", "officer"] = Field(
        description='The rank the recruit got, lowercased. Example: "soldier".'
    )


class SoldierRecruitedEvent(EventEnvelope):
    """Mod reports a new soldier with no name; the backend answers with name_soldier."""

    event: Literal["soldier_recruited"] = Field(
        description='Name of the event. "soldier_recruited" reports a nameless new soldier.'
    )
    occurred_at: AwareDatetime = occurred_at_field("recruited the soldier")
    data: SoldierRecruitedData = Field(description="Who was recruited. See SoldierRecruitedData.")


# What one report can carry. Each line is bounded like any chat line.
MAX_HEARD_LINES: Final = 8


class InformantReportData(ClosedModel):
    """Payload for informant_report: what the informant heard one player say."""

    player_uuid: PlayerUuid = Field(
        description=(
            "Minecraft UUID of the player who was overheard, in canonical 8-4-4-4-12 form. "
            'Set by the mod. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".'
        )
    )
    player_name: PlayerName = Field(
        description='The player\'s in-game name, 1 to 16 characters. Example: "Luciano".'
    )
    lines: Annotated[list[ChatText], Field(min_length=1, max_length=MAX_HEARD_LINES)] = Field(
        description=(
            "Public chat lines the informant heard the player say, oldest first, 1 to 8. Never "
            'private messages. Never logged at INFO. Example: ["I hate his taxes."].'
        )
    )


class InformantReportEvent(EventEnvelope):
    """Mod reports what the informant heard, as soon as he vanishes. No reply is expected."""

    event: Literal["informant_report"] = Field(
        description='Name of the event. "informant_report" carries what the informant heard.'
    )
    occurred_at: AwareDatetime = occurred_at_field("saw the informant vanish")
    data: InformantReportData = Field(
        description="Who was heard and what. See InformantReportData."
    )


# Every event has type "event", so they are told apart by their event name. The outer union in
# __init__.py discriminates on type first, then this union discriminates on event.
ModEvent = Annotated[
    PlayerChatEvent
    | DevModelEvent
    | LinesNeededEvent
    | MeetingNeededEvent
    | MeetingReplyEvent
    | GameEventEvent
    | SettingsChangedEvent
    | MemoryWipedEvent
    | SoldierRecruitedEvent
    | InformantReportEvent,
    Field(discriminator="event"),
]
