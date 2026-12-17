"""Handshake messages: hello from the mod, welcome from the backend.

New handshake messages go here.
"""

from typing import Annotated, Literal

from pydantic import Field, StringConstraints

from machiavillager.domain.protocol.common import (
    MAX_MOD_VERSION_LENGTH,
    MAX_MODELS,
    EnvelopeModel,
    LanguageTag,
    ModelName,
    ProfanityLevel,
    WireVersion,
)

MAX_WORLD_LENGTH = 100


class Hello(EnvelopeModel):
    """Sent by the mod after connecting. Carries its mod version and the protocol it speaks."""

    type: Literal["hello"] = Field(description='Message kind. Always "hello".')
    mod_version: Annotated[
        str, StringConstraints(min_length=1, max_length=MAX_MOD_VERSION_LENGTH)
    ] = Field(
        description=('Version of the mod, read from its own metadata by the mod. Example: "0.1.0".')
    )
    protocol: WireVersion = Field(
        description="Protocol version the mod speaks. Only 1 is accepted today."
    )

    # Not Optional on purpose: an explicit null must be rejected, and the default None still
    # applies when the key is absent.
    world: Annotated[str, StringConstraints(min_length=1, max_length=MAX_WORLD_LENGTH)] = Field(
        default=None,
        description=(
            'The world the mod is in, as "<level name>-<seed>", so the backend keeps one memory '
            "file per world. Omitted when the mod has no world name. Explicit null is rejected. "
            'Example: "New World-1234567890".'
        ),
    )  # type: ignore[assignment]

    # Not Optional on purpose: an explicit null must be rejected, and the default None still
    # applies when the key is absent.
    language: LanguageTag = Field(
        default=None,
        description=(
            'The language he speaks in this game, chosen in the mod\'s settings. Example: "pt-BR". '
            "Absent: the backend's default."
        ),
    )  # type: ignore[assignment]

    # Not Optional on purpose: an explicit null must be rejected, and the default None still
    # applies when the key is absent.
    profanity: ProfanityLevel = Field(
        default=None,
        description=(
            'How crude he is, chosen in the mod\'s settings: off, mild or full. Example: "full". '
            "Absent: the backend's default."
        ),
    )  # type: ignore[assignment]


class Welcome(EnvelopeModel):
    """Sent by the backend in answer to hello when the protocol version is supported."""

    type: Literal["welcome"] = Field(description='Message kind. Always "welcome".')
    protocol: WireVersion = Field(
        description="Protocol version the backend agreed to speak. Always 1 today."
    )

    # Not Optional on purpose: an explicit null must be rejected, and the default None still
    # applies when the key is absent.
    models: Annotated[list[ModelName], Field(max_length=MAX_MODELS)] = Field(
        default=None,
        description=(
            "Dev info: the models the backend can use, as provider:model, for the mod's command "
            "suggestions. Omitted unless the backend runs dev endpoints. Explicit null is "
            'rejected. Example: ["groq:qwen/qwen3.8-27b"].'
        ),
    )  # type: ignore[assignment]
