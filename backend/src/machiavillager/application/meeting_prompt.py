"""Builds the chat messages for one meeting script. Pure: no provider types, no I/O."""

from typing import Final

from machiavillager.application.line_batch_prompt import SECRECY_RULES, WORLD_RULE
from machiavillager.application.prompt_builder import (
    PROFANITY_RULES,
    ProfanityLevel,
    PromptMessage,
    persona_for_phase,
)
from machiavillager.domain.npc_state import (
    affinity_words,
    independence_words,
    mood_words,
    phase_words,
    register_words,
    secrecy_band,
    stance_words,
)
from machiavillager.domain.plan import SCHEME_ROLES, plan_facts, shown_scheme
from machiavillager.domain.protocol import MeetingNeededData
from machiavillager.domain.protocol.common import MeetingTopic, Scheme

# The request carries the whole task, so the user message only asks for the talk.
MEETING_USER_MESSAGE: Final = "Write the meeting."

# One meaning per topic. The village meaning points at the numbers given in the facts block.
# The status and the question change with the plan, so _topic_meaning words them.
TOPIC_MEANINGS: Final[dict[MeetingTopic, str]] = {
    "opening": "he greets the player by name and opens the meeting.",
    "status": "what he has been up to lately, fitting his phase.",
    "village": "he points out the village and writes both of its numbers, x and z, as given.",
    "bond": "how he feels about this player, as the feeling words above say.",
    "independence": "he says he does things on his own lately and needs nobody.",
    # The closing is said after the question, so it must not repeat it, and it must work whether or
    # not the player answered: the player may stay silent.
    "closing": (
        "he dismisses the player and ends the meeting. If a question came before, he does not "
        "repeat it, and the line works whether or not the player answered."
    ),
}


def build_meeting_prompt(
    persona: str,
    briefing: MeetingNeededData,
    *,
    language: str,
    profanity: ProfanityLevel,
) -> list[PromptMessage]:
    """Meeting rules, the phase's persona, the profanity rule and the facts, then the request."""

    # The count is in the rules, so the model writes one line per topic and no more.
    count = len(briefing.topics)
    secrecy = SECRECY_RULES[secrecy_band(briefing.affinity, briefing.stance)]

    # The plan is shown only to the bands that may hear it; the rule above wins over the topics.
    shown = shown_scheme(briefing.scheme, briefing.affinity, briefing.stance)

    # Plain text on purpose: the placeholders and numbers must reach the model exactly as written.
    rules = (
        f"Write exactly {count} lines he says out loud, one per topic listed below, IN THAT ORDER, "
        f"in the language with tag {language}.\n"
        "Together the lines are ONE short, coherent, serious talk he gives to this player in a "
        "meeting HE called. The player came because he asked: never write as if the player came "
        "to ask for a favor.\n"
        "Each line continues the previous one. No random jokes, no absurd comparisons, no "
        "unrelated topics: concrete and plain.\n"
        "Each line is at most 180 characters. Normal sentences with capital letters and "
        "punctuation. No emoji, no stage directions, no written laughter.\n"
        "Never use em dashes or en dashes; use commas or periods.\n"
        "Address the player by the given name where it is natural.\n"
        f"{WORLD_RULE}"
        f"{secrecy} This secrecy rule wins over the topic meanings.\n"
        "Answer by calling deliver_meeting once with the lines array, in topic order, and nothing "
        "else."
    )

    # Same order as the chat and batch prompts: rules, persona, profanity; the facts come after.
    return [
        PromptMessage("system", rules),
        PromptMessage("system", persona_for_phase(persona, briefing.phase)),
        PromptMessage("system", PROFANITY_RULES[profanity]),
        PromptMessage("system", _facts_block(briefing, shown)),
        PromptMessage("user", MEETING_USER_MESSAGE),
    ]


def _topic_meaning(topic: MeetingTopic, briefing: MeetingNeededData, shown: Scheme | None) -> str:
    """What one topic means for this talk. The question always names the post of the scheme."""

    # The question is always asked with its post; the secrecy rule above still wins over it.
    if topic == "question":
        role = SCHEME_ROLES[briefing.scheme]
        return (
            "he asks the player, plainly and in one sentence ending with a question mark, whether "
            f"they join him in the Emerald Empire as the {role}, named in the language of the talk."
        )

    # The status talks about the plan only when the plan line is in the facts.
    if topic == "status" and shown is not None:
        return "what he has been up to lately for his plan, fitting his phase."
    return TOPIC_MEANINGS[topic]


def _facts_block(briefing: MeetingNeededData, shown: Scheme | None) -> str:
    """The real facts of the meeting, in words, and the topics in the order they are spoken."""

    # Words for the feelings, never the numbers: the model must not be able to repeat them.
    lines = [
        f"Player: {briefing.player_name}.",
        f"His phase: {phase_words(briefing.phase)}.",
        f"His mood: {mood_words(briefing.mood)}.",
        f"Toward this player: {affinity_words(briefing.affinity)}. "
        f"{register_words(briefing.affinity)}",
        f"Toward his plan: {stance_words(briefing.stance)}.",
    ]
    # The plan itself, only when the band may hear it: the brand and how it is built.
    if shown is not None:
        lines.append(plan_facts(shown))
    lines.append(f"His independence: {independence_words(briefing.independence)}.")

    # Only a meeting with a village carries its numbers, so none reaches the prompt otherwise.
    if briefing.village is not None:
        lines.append(
            f"Village: x {briefing.village.x}, z {briefing.village.z}. "
            "Write both numbers exactly as given."
        )

    lines.append("Topics, in order:")
    lines.extend(
        f"{index}. {topic}: {_topic_meaning(topic, briefing, shown)}"
        for index, topic in enumerate(briefing.topics, start=1)
    )
    return "\n".join(lines)
