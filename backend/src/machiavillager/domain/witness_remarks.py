"""What he says out loud the moment he sees a player kill. Pure: no I/O, no model call."""

from typing import Final

# The kinds he reacts to; a few broken blocks are not worth a remark.
REMARKED_KINDS: Final = frozenset(
    {"villager_killed", "iron_golem_killed", "took_scepter", "lost_scepter"}
)

# Seconds before the same player can draw another remark, so a spree is not a monologue.
REMARK_COOLDOWN_SECONDS: Final = 60.0

_REMARKS: Final[dict[str, dict[str, tuple[str, ...]]]] = {
    "villager_killed": {
        "en": (
            "{name}. A villager. In front of me. I am writing that down.",
            "Hm. {name} spends my citizens like emeralds. Noted.",
            "You kill my people and expect me to smile, {name}?",
        ),
        "pt": (
            "{name}. Um aldeão. Bem na minha frente. Estou anotando.",
            "Hm. {name} gasta meus cidadãos como esmeraldas. Anotado.",
            "Mata meu povo e espera que eu sorria, {name}?",
        ),
    },
    "took_scepter": {
        "en": (
            "{name}. You hold my Scepter. Enjoy it. Thrones are borrowed, and I keep my receipts.",
            "A coup, {name}? Bold. I was drawing the same plan for you.",
            "Wear the crown while it fits, {name}. I am only getting started.",
        ),
        "pt": (
            "{name}. Você segura meu Cetro. Aproveite. Trono é emprestado, e eu guardo os recibos.",
            "Um golpe, {name}? Ousado. Eu desenhava o mesmo plano para você.",
            "Use a coroa enquanto serve, {name}. Eu estou só começando.",
        ),
    },
    "lost_scepter": {
        "en": (
            "The Scepter slipped from you, {name}. Power is heavy, and you were not.",
            "Already, {name}? I barely finished my speech.",
        ),
        "pt": (
            "O Cetro escapou de você, {name}. O poder é pesado, e você não era.",
            "Já, {name}? Eu mal terminei meu discurso.",
        ),
    },
    "iron_golem_killed": {
        "en": (
            "A golem, {name}? That was the empire's wall. I will remember.",
            "{name} breaks my iron guard and thinks I did not see.",
        ),
        "pt": (
            "Um golem, {name}? Era a muralha do império. Vou lembrar.",
            "{name} quebra minha guarda de ferro e acha que eu não vi.",
        ),
    },
}


def witness_remark(kind: str, name: str, language: str, pick: int) -> str | None:
    """The line for this kill in the world's language, or None for a kind he does not remark on.

    pick chooses among the variants (any int, wrapped), so the caller owns the randomness.
    """

    pools = _REMARKS.get(kind)
    if pools is None:
        return None
    # Only the primary subtag names the language, like language_name does; English is the default.
    primary = language.split("-")[0].lower()
    lines = pools["pt"] if primary == "pt" else pools["en"]
    return lines[pick % len(lines)].format(name=name)
