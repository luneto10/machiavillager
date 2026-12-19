"""LLM adapter plumbing shared by every writer: chains, one agent per model, the fallthrough."""

import logging
import time
from collections.abc import Awaitable
from dataclasses import dataclass
from typing import ClassVar, Final

from pydantic import BaseModel
from pydantic_ai import Agent, ToolOutput
from pydantic_ai.exceptions import ModelAPIError, UnexpectedModelBehavior, UsageLimitExceeded
from pydantic_ai.messages import ModelMessage
from pydantic_ai.models import Model
from pydantic_ai.models.openai import OpenAIChatModel, OpenAIChatModelSettings
from pydantic_ai.providers.openai import OpenAIProvider
from pydantic_ai.toolsets import AbstractToolset
from pydantic_ai.usage import RunUsage, UsageLimits

from machiavillager.application.prompt_builder import PromptMessage
from machiavillager.infrastructure.model_params import settings_for_label
from machiavillager.infrastructure.settings import (
    AZURE_PROVIDER,
    Settings,
    parse_model_pair,
)

logger = logging.getLogger(__name__)

# One output retry per model: a bad answer costs one more try, then the next model takes over.
MODEL_RETRIES: Final = 1
# Look tools: two fact lookups per reply at most; a third call ends that model's turn.
TOOL_CALLS_LIMIT: Final = 2

# A model in a chain, with the provider:model label the mod shows for it.
Pair = tuple[str, Model]


class ChainExhaustedError(ExceptionGroup):
    """Every model in the chain failed; the group holds one error per model tried."""


@dataclass(frozen=True, slots=True)
class ChainAnswer[Out: BaseModel]:
    """The first model that answered: its label, output, token usage and the whole wait."""

    label: str
    output: Out
    usage: RunUsage
    elapsed_ms: float


def build_routes[Out: BaseModel](
    pairs: list[Pair], output_type: type[Out], tool_name: str, description: str
) -> list[tuple[str, Agent[None, Out]]]:
    """One agent per model, built once, each keeping the label it answers under."""

    # Built here, not per request, so a request only pays for the call itself.
    # The tool is the only output, so a plain-text answer is rejected and falls through.
    return [
        (
            label,
            Agent(
                model,
                output_type=ToolOutput(output_type, name=tool_name, description=description),
                retries=MODEL_RETRIES,
            ),
        )
        for label, model in pairs
    ]


async def run_chain[Out: BaseModel](
    routes: list[tuple[str, Agent[None, Out]]],
    prompt: str,
    *,
    instructions: str,
    timeout_seconds: float,
    max_tokens: int,
    log_name: str,
    history: list[ModelMessage] | None = None,
    toolsets: list[AbstractToolset[None]] | None = None,
) -> ChainAnswer[Out]:
    """Ask the models in order and return the first usable answer.

    Raises ChainExhaustedError, with one error per model, when none of them answers.
    """

    # The cap only applies when tools are offered; a plain run has no tool calls to count.
    usage_limits = UsageLimits(tool_calls_limit=TOOL_CALLS_LIMIT) if toolsets else None

    # Timed from the first attempt, so the latency is the whole wait the player sat through.
    started = time.perf_counter()
    errors: list[Exception] = []
    for label, agent in routes:
        try:
            result = await agent.run(
                prompt,
                message_history=history,
                instructions=instructions,
                # Per route: the reply cap and field depend on the model.
                model_settings=settings_for_label(
                    label, max_tokens=max_tokens, timeout_seconds=timeout_seconds
                ),
                toolsets=toolsets,
                usage_limits=usage_limits,
            )
        except (ModelAPIError, UnexpectedModelBehavior, UsageLimitExceeded) as error:
            # A bad answer from one model does not end the chain; the next model gets its turn.
            # Azure content filters answer 400 (ModelHTTPError): the next model takes over.
            errors.append(error)
            # Type name and HTTP status only: the error text can hold player words or provider
            # details. The status (429 rate limit, 404 no access) says why and holds no text.
            logger.info(
                "%s %s failed (%s, status=%s), trying the next",
                log_name,
                label,
                type(error).__name__,
                getattr(error, "status_code", None),
            )
            continue

        elapsed_ms = (time.perf_counter() - started) * 1000
        usage = result.usage
        # Counts only, never text. cached: the input the provider served from its prompt cache.
        logger.info(
            "%s %s tokens in=%s cached=%s out=%s",
            log_name,
            label,
            usage.input_tokens,
            usage.cache_read_tokens,
            usage.output_tokens,
        )
        return ChainAnswer(label, result.output, usage, elapsed_ms)

    raise ChainExhaustedError("no model in the chain answered", errors)


def system_instructions(messages: list[PromptMessage]) -> str:
    """The system messages in order: rules, persona and state become the run instructions."""

    return "\n\n".join(message.content for message in messages if message.role == "system")


def split_messages(messages: list[PromptMessage]) -> tuple[str, str]:
    """Split a prompt into run instructions and the request, which is the last message."""

    return system_instructions(messages), messages[-1].content


def describe_error(error: BaseException) -> str:
    """Exception type names only, including the members of an exception group."""

    # An ExceptionGroup lists one error per model tried; their names show which failed.
    inner = [type(member).__name__ for member in getattr(error, "exceptions", ())]
    name = type(error).__name__
    return f"{name} ({', '.join(inner)})" if inner else name


def log_skipped(log_name: str, skipped: set[str]) -> None:
    """One INFO line names the pairs left out for lack of a key; keys are never printed."""

    if skipped:
        logger.info("%s pairs skipped, no key: %s", log_name, ", ".join(sorted(skipped)))


def build_chain(
    settings: Settings,
    chain_text: str,
    skipped: set[str],
    available: list[str],
) -> list[Pair]:
    """The pairs of a chain that have a key, in order; the rest are reported as skipped."""

    pairs: list[Pair] = []
    for item in chain_text.split(","):
        if not item.strip():
            continue
        provider, model_id = parse_model_pair(item.strip())
        pair = f"{provider}:{model_id}"

        # A provider without a key would fail with 401 on every call, so the pair is left out.
        key = settings.llm_key(provider)
        base_url = settings.llm_base_url(provider)
        if key is None or base_url is None:
            skipped.add(pair)

            # Azure's URL is per resource, so a missing one is named here; the key is never shown.
            if provider == AZURE_PROVIDER and base_url is None:
                logger.info("LLM pair %s skipped, MACHIAVILLAGER_AZURE_BASE_URL is not set", pair)
            continue
        pairs.append((pair, build_model(model_id, base_url, key)))

        # Listed once even when both chains name it, for the dev model suggestions.
        if pair not in available:
            available.append(pair)
    return pairs


def build_model(model_id: str, base_url: str, key: str) -> OpenAIChatModel:
    """One OpenAI-compatible chat model pointed at its provider's base URL."""

    client = OpenAIProvider(base_url=base_url, api_key=key)

    # gpt-oss reasons before it answers; low effort keeps the reply inside the time budget.
    model_settings = (
        OpenAIChatModelSettings(openai_reasoning_effort="low")
        if model_id.startswith("openai/gpt-oss")
        else None
    )
    return OpenAIChatModel(model_id, provider=client, settings=model_settings)


class ChainWriter[Out: BaseModel]:
    """Base of the one-shot writers: one chain, one tool, the first model that answers wins."""

    # The prefix of every log line, such as "LLM batch"; each writer sets its own.
    log_name: ClassVar[str]
    # What a failed request leaves undone, such as "no lines written", for the failure logs.
    failure_outcome: ClassVar[str]

    def __init__(
        self,
        pairs: list[Pair],
        output_type: type[Out],
        tool_name: str,
        description: str,
        *,
        timeout_seconds: float,
        max_tokens: int,
    ) -> None:
        # Built once here, so a request only pays for its own call.
        self._routes = build_routes(pairs, output_type, tool_name, description)

        # Kept so each route builds its own settings: the cap depends on the model.
        self._timeout_seconds = timeout_seconds
        self._max_tokens = max_tokens

    @property
    def has_models(self) -> bool:
        """True when at least one model has a key, so a request can be answered at all."""

        return bool(self._routes)

    @classmethod
    def pairs_from_settings(cls, settings: Settings, chain_text: str) -> list[Pair]:
        """The chain's pairs that have a key; the skipped ones are logged once."""

        skipped: set[str] = set()
        pairs = build_chain(settings, chain_text, skipped, [])
        log_skipped(cls.log_name, skipped)
        return pairs

    async def _ask(self, messages: list[PromptMessage]) -> ChainAnswer[Out] | None:
        """Run the chain on a built prompt; None, logged once, when every model failed."""

        instructions, prompt = split_messages(messages)
        try:
            return await run_chain(
                self._routes,
                prompt,
                instructions=instructions,
                timeout_seconds=self._timeout_seconds,
                max_tokens=self._max_tokens,
                log_name=self.log_name,
            )
        except ChainExhaustedError:
            logger.warning("%s: every model failed, %s", self.log_name, self.failure_outcome)
            return None

    async def _guarded[Fallback](self, work: Awaitable[Fallback], fallback: Fallback) -> Fallback:
        """Await the work; on any failure log the type names only and return the fallback."""

        try:
            return await work
        except Exception as error:
            # Type name only: the error text can hold provider details.
            logger.warning(
                "%s failed, %s: %s", self.log_name, self.failure_outcome, describe_error(error)
            )
            return fallback
