"""The settings the player chose in the mod: the language he speaks and how crude he is.

Each one falls back to its server default when the mod does not send it. Everything reads them at
call time, so a change in game applies to the next line, not the next restart.
"""

from typing import Final

from machiavillager.domain.protocol.common import ProfanityLevel

ENGLISH_NAME: Final = "English"
BRAZILIAN_PORTUGUESE_NAME: Final = "Brazilian Portuguese"


def language_name(tag: str) -> str:
    """The name the model reads for a language tag. Unknown tags are passed through as they are."""

    # Only the primary subtag names the language, so "pt-BR" and "pt" are both Portuguese.
    primary = tag.split("-")[0].lower()
    if primary == "pt":
        return BRAZILIAN_PORTUGUESE_NAME
    if primary == "en":
        return ENGLISH_NAME
    return tag


class GameSettings:
    """The language and profanity in use now, each back to its default when the mod sends none."""

    def __init__(self, default_language: str, default_profanity: ProfanityLevel) -> None:
        self._default_language = default_language
        self._default_profanity = default_profanity
        self._language = default_language
        self._profanity = default_profanity

    def language(self) -> str:
        return self._language

    def profanity(self) -> ProfanityLevel:
        return self._profanity

    def apply(self, language: str | None, profanity: ProfanityLevel | None) -> None:
        """Set both settings; None puts that one back to its default."""

        self._language = self._default_language if language is None else language
        self._profanity = self._default_profanity if profanity is None else profanity
