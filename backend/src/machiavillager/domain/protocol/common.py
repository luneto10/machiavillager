"""Shared protocol pieces: limits, id patterns, reusable field types, base models."""

import re
from typing import Annotated, Any, Final, Literal
from uuid import UUID

from pydantic import (
    BaseModel,
    BeforeValidator,
    ConfigDict,
    Field,
    StringConstraints,
    WithJsonSchema,
)

PROTOCOL_VERSION: Final = 1
JSON_SCHEMA_DIALECT: Final = "https://json-schema.org/draft/2020-12/schema"
SCHEMA_TITLE: Final = "Machiavillager bridge protocol"
SCHEMA_DESCRIPTION: Final = (
    "Messages exchanged between the Minecraft mod and the Python backend over one WebSocket. "
    "Every message is one JSON object with v and type. "
    "Design and wire rules: docs/decisions/0004-bridge-protocol.md."
)

# Limits. The business rules they encode are explained in docs/decisions/0004-bridge-protocol.md.
MAX_MOD_VERSION_LENGTH: Final = 32
MAX_SPEAK_LINES: Final = 8
MAX_LINE_LENGTH: Final = 256
MIN_TIMEOUT_MS: Final = 100
MAX_TIMEOUT_MS: Final = 120_000
MAX_REASON_LENGTH: Final = 200
MAX_DETAIL_LENGTH: Final = 500
MAX_PLAYER_NAME_LENGTH: Final = 16
MAX_CHAT_TEXT_LENGTH: Final = 256
MAX_NEARBY_PLAYERS: Final = 16
# Dev info only: the model that wrote a reply, and the models the backend can switch to.
MAX_MODEL_NAME_LENGTH: Final = 80
MAX_MODELS: Final = 16
MAX_LATENCY_MS: Final = 600_000
# Affinity and independence share the mod's 0..100 scale.
MIN_RELATIONSHIP_SCORE: Final = 0
MAX_RELATIONSHIP_SCORE: Final = 100
# One suggestion moves affinity by at most 10 either way; the mod applies its own cap on top.
MIN_AFFINITY_DELTA: Final = -10
MAX_AFFINITY_DELTA: Final = 10
MAX_FEELING_REASON_LENGTH: Final = 120
# A batch is the pool of lines for one key, sent in one message. Its line length is separate from
# MAX_LINE_LENGTH, which limits speech.
MAX_BATCH_LINES: Final = 30
MAX_BATCH_LINE_LENGTH: Final = 160
# A meeting is one short talk: one line per topic, written in one call and spoken in order.
MAX_QUERIES: Final = 3
MAX_QUERY_ARG_LENGTH: Final = 40
MAX_FACTS: Final = 8
MAX_FACT_LENGTH: Final = 160
MAX_MEETING_ID_LENGTH: Final = 64
MIN_MEETING_TOPICS: Final = 2
# Eight: opening, status, village, gossip, bond, independence, question and closing can all come up.
MAX_MEETING_TOPICS: Final = 8
MAX_MEETING_LINE_LENGTH: Final = 200
# What he may ask for in one request: from one item to a full stack of 64.
MIN_DEBT_AMOUNT: Final = 1
MAX_DEBT_AMOUNT: Final = 64
# How many Minecraft days a request runs: one to a week.
MIN_DEBT_DAYS: Final = 1
MAX_DEBT_DAYS: Final = 7

# The most blocks one window of breaks can count, and so the most one witnessed event carries.
MAX_WITNESSED_COUNT: Final = 100_000
# Block coordinates stay inside the vanilla world border and build height limits.
MAX_HORIZONTAL_COORDINATE: Final = 30_000_000
MAX_VERTICAL_COORDINATE: Final = 2_048
MAX_DIMENSION_LENGTH: Final = 64
# A BCP 47 style language tag, e.g. "en" or "pt-BR". The same pattern as the backend's settings.
MAX_LANGUAGE_LENGTH: Final = 16
LANGUAGE_PATTERN: Final = r"^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})?$"

# Identifiers are prefixed so a log line shows what kind of id it is.
ACTION_ID_PATTERN: Final = r"^act_[A-Za-z0-9]{8,32}$"
EVENT_ID_PATTERN: Final = r"^evt_[A-Za-z0-9]{8,32}$"
CONVERSATION_ID_PATTERN: Final = r"^conv_[A-Za-z0-9]{8,32}$"
CANONICAL_UUID_PATTERN: Final = (
    r"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
)

ActionId = Annotated[str, StringConstraints(pattern=ACTION_ID_PATTERN)]
EventId = Annotated[str, StringConstraints(pattern=EVENT_ID_PATTERN)]
ConversationId = Annotated[str, StringConstraints(pattern=CONVERSATION_ID_PATTERN)]
SpeakLine = Annotated[str, StringConstraints(min_length=1, max_length=MAX_LINE_LENGTH)]
# A bark is a short call, a hint points somewhere, a mutter is said to himself. Hurt and teleport
# are his reactions to the player; the meeting kinds are said in a meeting he summons.
LineKind = Literal[
    "bark",
    "hint",
    "mutter",
    "hurt",
    "teleport",
    "meeting_opening",
    "meeting_status",
    "meeting_village",
    "meeting_bond",
    "meeting_independence",
    "meeting_closing",
    "meeting_rude",
]
# The affinity band a pool is keyed by: the same five bands as AFFINITY_BANDS in npc_state.py.
NpcBand = Literal["despised", "distrusted", "neutral", "liked", "adored"]
# The world around him when he mutters: a separate pool per situation, and none for the plain pool.
NpcSituation = Literal[
    "night",
    "rain",
    "despised_near",
    "debtor_near",
    "failed_request_near",
    "delivered_request_near",
    "returned_near",
]
# The parts of a summoned meeting, in the order the talk can take. "village" only when he has one
# to point out; "gossip" only when he has someone to talk badly about; "question" asks the player to
# join him and is always the second to last part. The events model checks those rules, and the rules
# around opening and closing.
MeetingTopic = Literal[
    "opening",
    "status",
    "village",
    "gossip",
    "debt",
    "request",
    "bond",
    "independence",
    "question",
    "closing",
    "confession",
    "anecdote",
    "gloat",
    "interrogation",
    "decree",
    "bargain",
]
# The shape of one meeting: the mod picks it by dice and state so no two talks in a row feel alike.
MeetingFormat = Literal[
    "balance", "anecdote", "gloat", "interrogation", "confession", "decree", "bargain", "commission"
]
MeetingId = Annotated[str, StringConstraints(min_length=1, max_length=MAX_MEETING_ID_LENGTH)]
MeetingLine = Annotated[str, StringConstraints(min_length=1, max_length=MAX_MEETING_LINE_LENGTH)]
# Where the player stands on his plan. Separate from affinity: affinity is feeling, stance is
# commitment. Only the mod changes it; the backend reads it.
Stance = Literal["undecided", "ally", "dissident"]
# The player's answer to the closing question, as the backend classifies it.
ReplyAnswer = Literal["agree", "refuse", "unsure"]
# How the Emerald Empire is built in this world. The mod rolls it once per world and sends it; the
# backend reads it as a fact and never changes it. The brand is always the Emerald Empire.
Scheme = Literal["legion", "emerald_bank", "the_order"]

# The side a player stands on in the empire. Set by the mod from what the player did.
Side = Literal["neutral", "loyal", "resistance"]
# An item he may ask a player for: a namespaced Minecraft item id such as minecraft:bread. The mod
# checks the game's registry, its blacklist, the phase's tier and the amount budget. The backend
# checks only the shape.
ITEM_ID_PATTERN: Final = r"^[a-z0-9_.-]+:[a-z0-9_/.-]+$"
MAX_ITEM_ID_LENGTH: Final = 80
ItemId = Annotated[str, StringConstraints(pattern=ITEM_ID_PATTERN, max_length=MAX_ITEM_ID_LENGTH)]
# Braces are allowed only as the placeholders {player}, {x} and {z}, which the mod fills in before
# it speaks. Any other brace would be spoken as is, so it is refused here.
BatchLine = Annotated[
    str,
    StringConstraints(
        min_length=1,
        max_length=MAX_BATCH_LINE_LENGTH,
        pattern=r"^(?:[^{}]|\{player\}|\{x\}|\{z\})+$",
    ),
]
Reason = Annotated[str, StringConstraints(max_length=MAX_REASON_LENGTH)]
# The refusal reasons the mod sends, as spelled on the wire. Reason stays free text on the wire, so
# an unknown spelling is still accepted; this list is what the backend knows how to explain.
ActionReason = Literal[
    "npc_unavailable",
    "busy",
    "player_offline",
    "rate_limited",
    "invalid_lines",
    "invalid_meeting",
    "invalid_meeting_reply",
    "refused",
    "unknown_player",
    "invalid_delta",
    "capped",
    "no_npc",
    "query_failed",
    "not_following",
    "invalid_sound",
    "unknown_item",
    "forbidden_item",
    "item_not_in_phase",
    "amount_over_budget",
]
# The sounds he can play. The mod maps each name to a vanilla sound; any other name is refused.
SoundName = Literal["villager_yes", "villager_no", "villager_celebrate", "bell", "thunder"]
# What he can look at before he answers. The mod answers each kind from the real world.
QueryKind = Literal["village", "structure", "ore", "recipe", "nearby", "player", "world"]
QueryArg = Annotated[str, StringConstraints(min_length=1, max_length=MAX_QUERY_ARG_LENGTH)]
Fact = Annotated[str, StringConstraints(min_length=1, max_length=MAX_FACT_LENGTH)]
ErrorCode = Literal["bad_message", "unsupported_protocol", "unauthorized", "internal"]
# Why the mod forwarded a chat line. "private" is the @m channel; the rest are public chat.
ChatAddress = Literal["name", "conversation", "near", "butt_in", "private"]
# Mod's Phase and Mood enums, lowercased.
NpcPhase = Literal["partner", "seeds", "proposal", "regime", "war"]
NpcMood = Literal["calm", "bored", "irritated"]
# What he does if the speaker asks him to come, decided by the mod from his mood, how much he
# cares about the speaker, whether they share a dimension and whether he just went to them.
ComeAnswer = Literal["comes", "refuses", "other_dimension", "just_came"]
# A namespaced dimension id such as minecraft:the_nether. The pattern keeps markup out of the
# prompt, where the id is written as is.
Dimension = Annotated[
    str,
    StringConstraints(
        min_length=3, max_length=MAX_DIMENSION_LENGTH, pattern=r"^[a-z0-9_.-]+:[a-z0-9_./-]+$"
    ),
]
# Minecraft names use letters, digits and underscore only. The pattern also keeps a name from
# carrying markup into the prompt, where it is written unescaped.
# provider:model, e.g. groq:qwen/qwen3.8-27b. Only the length is checked: ids are free text.
ModelName = Annotated[str, StringConstraints(min_length=1, max_length=MAX_MODEL_NAME_LENGTH)]
PlayerName = Annotated[
    str,
    StringConstraints(min_length=1, max_length=MAX_PLAYER_NAME_LENGTH, pattern=r"^[A-Za-z0-9_]+$"),
]
# What a player typed. Shared by player_chat and meeting_reply, so both keep the same limits.
ChatText = Annotated[str, StringConstraints(min_length=1, max_length=MAX_CHAT_TEXT_LENGTH)]
LanguageTag = Annotated[
    str, StringConstraints(pattern=LANGUAGE_PATTERN, max_length=MAX_LANGUAGE_LENGTH)
]
# How crude he is allowed to be: the server default, or what the player chose in the mod.
ProfanityLevel = Literal["off", "mild", "full"]


def _require_canonical_uuid(value: object) -> object:
    # Pydantic's UUID type also accepts unhyphenated input. The wire only allows 8-4-4-4-12,
    # so the check runs before pydantic parses the value.
    if isinstance(value, str) and re.fullmatch(CANONICAL_UUID_PATTERN, value) is None:
        raise ValueError("must be a canonical 8-4-4-4-12 UUID")
    return value


# The pattern is written into the schema too, so the generated file carries the same rule.
PlayerUuid = Annotated[
    UUID,
    BeforeValidator(_require_canonical_uuid),
    WithJsonSchema({"type": "string", "format": "uuid", "pattern": CANONICAL_UUID_PATTERN}),
]


def _reject_boolean(value: object) -> object:
    # Python treats True == 1, so Literal[1] would accept JSON true. Booleans are refused first.
    if isinstance(value, bool):
        raise ValueError("must be the number 1, not a boolean")
    return value


# Wire version field type. Used for both v and the protocol negotiation field.
WireVersion = Annotated[Literal[PROTOCOL_VERSION], BeforeValidator(_reject_boolean)]


def without_none(**fields: Any) -> dict[str, Any]:
    """The fields that have a value. The contract refuses an explicit null, so None is left out."""

    return {name: value for name, value in fields.items() if value is not None}


# Numeric ranges the models share, written once so every field carries the same bounds.
RelationshipScore = Annotated[int, Field(ge=MIN_RELATIONSHIP_SCORE, le=MAX_RELATIONSHIP_SCORE)]
HorizontalCoordinate = Annotated[
    int, Field(ge=-MAX_HORIZONTAL_COORDINATE, le=MAX_HORIZONTAL_COORDINATE)
]
VerticalCoordinate = Annotated[int, Field(ge=-MAX_VERTICAL_COORDINATE, le=MAX_VERTICAL_COORDINATE)]
TimeoutMs = Annotated[int, Field(ge=MIN_TIMEOUT_MS, le=MAX_TIMEOUT_MS)]


class ClosedModel(BaseModel):
    """Base for every bridge model. Unknown keys are rejected and values are immutable."""

    # extra="forbid" becomes additionalProperties false. strict stops pydantic from coercing
    # "30000" into an int, which the JSON Schema would reject.
    model_config = ConfigDict(extra="forbid", frozen=True, strict=True)


class EnvelopeModel(ClosedModel):
    """Base for top-level messages. Every message carries the wire version."""

    v: WireVersion = Field(
        description="Wire version of the message. Always 1. A breaking change bumps it."
    )


class ActionEnvelope(EnvelopeModel):
    """Base for the actions the backend sends: the type and the id every status echoes."""

    type: Literal["action"] = Field(description='Message kind. Always "action".')
    request_id: ActionId = Field(
        description=(
            "Generated by the backend: act_ followed by 16 random hex characters. Unique per "
            "action; every action_status for this action echoes it. "
            "Example: act_3fa9c01b7e2d4f60."
        )
    )


class EventEnvelope(EnvelopeModel):
    """Base for the events the mod sends: the type and the id that is unique per event."""

    type: Literal["event"] = Field(description='Message kind. Always "event".')
    event_id: EventId = Field(
        description=(
            "Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. "
            "Example: evt_01HZX8K2M9."
        )
    )


class PlayerLedger(ClosedModel):
    """What he has counted about one player: kills, gifts, requests, deaths, and days since seen."""

    killed_him: int = Field(
        ge=0, description="How many times this player killed him. Set by the mod. Example: 3."
    )
    gifts: int = Field(
        ge=0, description="How many pumpkin pies he accepted from them. Set by the mod. Example: 2."
    )
    requests_delivered: int = Field(
        ge=0,
        description="How many of their requests were paid in full. Set by the mod. Example: 1.",
    )
    requests_failed: int = Field(
        ge=0, description="How many of their requests ran out unpaid. Set by the mod. Example: 1."
    )
    player_deaths: int = Field(
        ge=0, description="How many times this player died. Set by the mod. Example: 4."
    )
    days_since_first_met: int = Field(
        ge=0, description="Game days since he first met this player. Set by the mod. Example: 12."
    )
    days_since_last_seen: int = Field(
        ge=0,
        description="Game days since this player last left the world. Set by the mod. Example: 1.",
    )


def timeout_ms_field(example: int = 30_000) -> Any:
    """The timeout_ms field of an action, with its own example value."""

    # Same words for every action, so the generated schema reads the same under each one.
    return Field(
        description=(
            "How long the mod may take before the action is reported as failed with reason "
            f"timeout, in milliseconds. Between {MIN_TIMEOUT_MS} and {MAX_TIMEOUT_MS}. "
            f"Example: {example}."
        )
    )


def occurred_at_field(moment: str) -> Any:
    """The occurred_at field of an event; `moment` says what the mod did, e.g. "saw the chat"."""

    return Field(
        description=(
            f"When the mod {moment}, from the mod's clock, in UTC with the Z suffix. "
            "Example: 2026-10-18T12:00:00Z."
        )
    )
