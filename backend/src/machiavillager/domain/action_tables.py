"""The words the action gate reads. Data only: no logic lives here.

Keys are normalized text (lowercase, no accents, no punctuation), because the gate normalizes the
player's line before it matches anything. Each group is broad on purpose: a word that wrongly opens
a tool costs one extra model call, while a miss means he cannot act when asked.
"""

from typing import Final

FOLLOW_WORDS: Final = (
    "follow",
    "come",
    "come here",
    "with me",
    "segue",
    "seguir",
    "siga",
    "vem",
    "venha",
    "vir",
    "aqui",
    "comigo",
)

STOP_WORDS: Final = (
    "stop",
    "stay",
    "wait",
    "halt",
    "para",
    "pare",
    "parar",
    "fica",
    "fique",
    "espera",
    "chega",
)

SOUND_WORDS: Final = (
    "sound",
    "noise",
    "song",
    "music",
    "bell",
    "thunder",
    "som",
    "barulho",
    "musica",
    "toca",
    "sino",
    "trovao",
)
