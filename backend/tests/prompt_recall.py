"""Lets a test pass the recall fields flat, as before SpeakerRecall grouped them."""

from machiavillager.application.prompt_builder import SpeakerRecall

# The keyword names tests use, and the SpeakerRecall field each one fills.
_FIELDS = {
    "memories": "notes",
    "goals": "goals",
    "hearsay": "hearsay",
    "promises": "promises",
    "caught_lies": "caught_lies",
    "ledger": "ledger",
    "epithet": "epithet",
    "moments": "moments",
    "chronicle": "chronicle",
    "past_summary": "summary",
    "is_new": "is_new",
}


def with_recall(kwargs: dict) -> dict:
    """The kwargs for build_prompt, with the recall fields gathered into one SpeakerRecall."""

    rest = dict(kwargs)
    recall = {field: rest.pop(name) for name, field in _FIELDS.items() if name in rest}
    return {**rest, "recall": SpeakerRecall(**recall)}
