"""Builds the prompt that names one new soldier. Pure: no provider types, no I/O."""

from typing import Final

from machiavillager.application.black_book_prompt import clamp_text
from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.domain.protocol.actions import MAX_SOLDIER_NAME_LENGTH

NAME_INSTRUCTION: Final = (
    "You are naming a new recruit of the Emerald Empire, a parody army of villagers. Rank: {rank}. "
    "Invent ONE name for them in {language}: one to three words, at most {limit} characters, "
    "funny or grandly pompous, fitting a blocky medieval village. Not a real person or a real "
    "regime. No quotes, no emoji, no title. Do not reuse these names: {taken}."
)
NONE_TAKEN: Final = "none yet"


def soldier_name_prompt(rank: str, taken: list[str], *, language: str) -> list[PromptMessage]:
    """One instruction that carries the rank, the language and the names already in use."""

    return [
        PromptMessage(
            "system",
            NAME_INSTRUCTION.format(
                rank=rank,
                language=language,
                limit=MAX_SOLDIER_NAME_LENGTH,
                taken=", ".join(taken) if taken else NONE_TAKEN,
            ),
        ),
        PromptMessage("user", "Give the name."),
    ]


def clean_soldier_name(text: str) -> str | None:
    """The name cut to the protocol limit, or None when nothing is left."""

    return clamp_text(text.strip().strip("\"'"), MAX_SOLDIER_NAME_LENGTH)
