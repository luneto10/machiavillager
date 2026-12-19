"""Builds the prompt that writes a world's secret story, and the persona block that carries it.
Pure: no provider types, no I/O."""

from typing import Final

from machiavillager.application.black_book_prompt import clamp_text
from machiavillager.application.prompt_builder import PromptMessage, persona_for_phase

# He is the same person in every phase of the story: the partner section is the one he speaks from.
SEED_PHASE: Final = "partner"
MAX_SEED_LENGTH: Final = 900

SEED_INSTRUCTION: Final = (
    "Write the secret story of this one Machiavillager, who is the villain of this Minecraft "
    "world. Build on the ingredients below and make each concrete with an invented name, place or "
    "detail. Write exactly one line per ingredient, each starting with its label and a colon, one "
    "or two sentences each, at most {limit} characters in total, in {language}. Dark humor, no "
    "gore, nothing about real people or regimes. No emoji, no title."
)
SEED_BLOCK: Final = (
    "His secret story in this world:\n{seed}\n"
    "He never recites it. In each talk, one detail of it slips out in passing (a name, a place, "
    "a motif), in his own words. Never the whole."
)


def story_seed_prompt(
    ingredients: dict[str, str], persona: str, language: str
) -> list[PromptMessage]:
    """The persona, the instruction, then one line per ingredient the dice picked."""

    lines = "\n".join(f"{label}: {pick}" for label, pick in ingredients.items())
    return [
        PromptMessage("system", persona_for_phase(persona, SEED_PHASE)),
        PromptMessage("system", SEED_INSTRUCTION.format(limit=MAX_SEED_LENGTH, language=language)),
        PromptMessage("user", lines),
    ]


def clamp_story_seed(text: str) -> str | None:
    """Strip the story, drop it when empty, and cut it at a word boundary to the limit."""

    return clamp_text(text, MAX_SEED_LENGTH)


def with_story(persona: str, seed: str | None) -> str:
    """The persona with the world's secret story under it; the persona alone when there is none."""

    if seed is None:
        return persona
    return f"{persona}\n\n{SEED_BLOCK.format(seed=seed)}"
