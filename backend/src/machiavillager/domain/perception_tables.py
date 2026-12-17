"""The words and cues the perception detector reads. Data only: no logic lives here.

Keys are normalized text (lowercase, no accents, no punctuation), because the detector
normalizes the player's line before it matches anything.
"""

from typing import Final

# Cues that say a player asks where something is or how far it is. Regex fragments, so a stem can
# take a suffix; each is matched on word boundaries.
LOCATION_CUES: Final = (
    "onde",
    "cade",
    "perto",
    "proxim\\w*",
    "achar\\w*",
    "encontr\\w*",
    "tem",
    "existe\\w*",
    "where",
    "near\\w*",
    "find\\w*",
    "closest",
    "nearest",
    "how far",
    "quao longe",
    "distancia",
)

# Nearby is asked with its own words, so the location cues plus these count as a cue for it.
NEARBY_CUES: Final = (*LOCATION_CUES, "aqui", "here", "around", "ao redor", "em volta")

# A recipe is asked with a strong cue alone, or with a weak one that names the thing: "como faco"
# alone is ordinary chat, but "como faco uma picareta" asks for a recipe.
STRONG_RECIPE_CUES: Final = ("receita", "recipe", "craft\\w*", "fabricar")
WEAK_RECIPE_CUES: Final = (
    "como (?:faz|faco|fazer|fabrico)",
    "how (?:do i|to) make",
)
RECIPE_DETERMINERS: Final = ("um", "uma", "uns", "umas", "o", "a", "os", "as", "an", "the", "some")

ORES: Final[dict[str, str]] = {
    "diamante": "diamond",
    "diamond": "diamond",
    "ferro": "iron",
    "iron": "iron",
    "ouro": "gold",
    "gold": "gold",
    "carvao": "coal",
    "coal": "coal",
    "esmeralda": "emerald",
    "emerald": "emerald",
    "redstone": "redstone",
    "lapis": "lapis",
    "lazuli": "lapis",
    "cobre": "copper",
    "copper": "copper",
}

STRUCTURES: Final[dict[str, str]] = {
    "fortaleza do nether": "fortress",
    "nether fortress": "fortress",
    "fortress": "fortress",
    "fortaleza": "fortress",
    "bastiao": "bastion",
    "bastion": "bastion",
    "stronghold": "stronghold",
    "fortaleza do end": "stronghold",
    "portal do end": "stronghold",
    "monumento": "monument",
    "monument": "monument",
    "mansao": "mansion",
    "mansion": "mansion",
}

VILLAGE_WORDS: Final = (
    "aldeia",
    "aldeias",
    "vila",
    "vilas",
    "vilarejo",
    "vilarejos",
    "village",
    "villages",
)

NEARBY_WORDS: Final = (
    "mobs",
    "mob",
    "monstros",
    "monstro",
    "monsters",
    "monster",
    "jogadores",
    "jogador",
    "players",
    "player",
    "ao redor",
    "em volta",
)

# Who is asked about. Counts only with a place cue below: a bare "quem eh voce?" asks nothing.
NEARBY_SUBJECTS: Final = ("quem", "alguem", "anyone", "who")
# "por perto" is covered by "perto". "tem" is left out: it cues ores, not who is near.
NEARBY_PLACE_CUES: Final = ("perto", "aqui", "here", "ao redor", "em volta", "around", "nearby")

# A tool and a material make one item: "<material>_<tool>", e.g. diamond_pickaxe.
TOOLS: Final[dict[str, str]] = {
    "picareta": "pickaxe",
    "pickaxe": "pickaxe",
    "espada": "sword",
    "sword": "sword",
    "machado": "axe",
    "axe": "axe",
    "pa": "shovel",
    "shovel": "shovel",
    "enxada": "hoe",
    "hoe": "hoe",
}

TOOL_MATERIALS: Final[dict[str, str]] = {
    "madeira": "wooden",
    "wooden": "wooden",
    "pedra": "stone",
    "stone": "stone",
    "ferro": "iron",
    "iron": "iron",
    "ouro": "golden",
    "gold": "golden",
    "golden": "golden",
    "diamante": "diamond",
    "diamond": "diamond",
    "netherite": "netherite",
}

# An armor piece and a material make one item too: "<material>_<piece>", e.g. iron_helmet.
ARMOR_PIECES: Final[dict[str, str]] = {
    "capacete": "helmet",
    "helmet": "helmet",
    "peitoral": "chestplate",
    "chestplate": "chestplate",
    "calca": "leggings",
    "leggings": "leggings",
    "bota": "boots",
    "botas": "boots",
    "boots": "boots",
}

ARMOR_MATERIALS: Final[dict[str, str]] = {
    "couro": "leather",
    "leather": "leather",
    "ferro": "iron",
    "iron": "iron",
    "ouro": "golden",
    "gold": "golden",
    "golden": "golden",
    "diamante": "diamond",
    "diamond": "diamond",
    "netherite": "netherite",
}

# Items that need no material: the id is fixed, so the name alone is enough.
ITEMS: Final[dict[str, str]] = {
    "mesa de trabalho": "crafting_table",
    "crafting table": "crafting_table",
    "fornalha": "furnace",
    "furnace": "furnace",
    "tocha": "torch",
    "torch": "torch",
    "cama": "white_bed",
    "bed": "white_bed",
    "bau": "chest",
    "chest": "chest",
    "arco": "bow",
    "bow": "bow",
    "flecha": "arrow",
    "arrow": "arrow",
    "balde": "bucket",
    "bucket": "bucket",
    "tesoura": "shears",
    "shears": "shears",
    "pao": "bread",
    "bread": "bread",
    "bolo": "cake",
    "cake": "cake",
    "torta de abobora": "pumpkin_pie",
    "pumpkin pie": "pumpkin_pie",
    "bussola": "compass",
    "compass": "compass",
    "mapa": "map",
    "map": "map",
    "relogio": "clock",
    "clock": "clock",
    "trilho": "rail",
    "rail": "rail",
    "barco": "oak_boat",
    "boat": "oak_boat",
    "vara de pescar": "fishing_rod",
    "fishing rod": "fishing_rod",
    "escudo": "shield",
    "shield": "shield",
    "tnt": "tnt",
    "funil": "hopper",
    "hopper": "hopper",
    "mesa de encantamento": "enchanting_table",
    "enchanting table": "enchanting_table",
    "bigorna": "anvil",
    "anvil": "anvil",
    "isqueiro": "flint_and_steel",
    "flint and steel": "flint_and_steel",
    "escada de mao": "ladder",
    "ladder": "ladder",
    "porta": "oak_door",
    "door": "oak_door",
    "cerca": "oak_fence",
    "fence": "oak_fence",
    "vidro": "glass",
    "glass": "glass",
    "tijolo": "bricks",
    "brick": "bricks",
    "livro": "book",
    "book": "book",
    "estante": "bookshelf",
    "bookshelf": "bookshelf",
}

# What he asks about himself: his health, hunger, what he holds and what he looks at. Regex
# fragments like the location cues above.
PLAYER_STATE_CUES: Final = (
    "minha vida esta",
    "minha vida ta",
    "meu hp",
    "quanta vida eu tenho",
    "to com fome",
    "minha fome",
    "estou ferido",
    "my health",
    "how much health",
    "am i hungry",
    "i am hungry",
)
PLAYER_HELD_CUES: Final = (
    "o que tenho na mao",
    "o que estou segurando",
    "o que eu to segurando",
    "what am i holding",
    "what do i have in my hand",
)
PLAYER_LOOK_CUES: Final = (
    "o que estou olhando",
    "o que (eu )?to olhando",
    "olhando (pro|pra|para) que",
    "estou olhando (pro|pra|para) que",
    "o que e isso que to olhando",
    "what am i looking at",
)
# "como estou" alone is ordinary chat: it counts only with one of these state words after it.
PLAYER_HOW_CUES: Final = ("como estou",)
PLAYER_STATE_WORDS: Final = ("vida", "fome", "hp", "saude", "ferido", "machucado")

# What he asks about the world: the time, the weather, the biome, the difficulty and the light.
WORLD_TIME_CUES: Final = (
    "que horas",
    "e dia ou noite",
    "ja e noite",
    "ta de noite",
    "what time is it",
    "is it night",
    "is it day",
)
WORLD_WEATHER_CUES: Final = (
    "ta chovendo",
    "vai chover",
    "esta chovendo",
    "tem tempestade",
    "como esta o clima",
    "como ta o clima",
    "qual o clima",
    "clima hoje",
    "previsao do tempo",
    "is it raining",
    "what is the weather",
)
WORLD_BIOME_CUES: Final = (
    "que bioma",
    "qual bioma",
    "qual o bioma",
    "bioma aqui",
    "em que bioma",
    "what biome",
)
WORLD_DIFFICULTY_CUES: Final = (
    "qual a dificuldade",
    "qual e a dificuldade",
    "what difficulty",
    "quanta luz",
    "esta escuro aqui",
)

# The broad gate: words that say a line is probably about the world or the player. It is wider than
# the detector on purpose: a line the gate lets through costs one extra model call, a miss loses the
# fact. "dia" alone is left out, since "bom dia" and "que dia lindo" are plain chat.
GATE_PLACE_WORDS: Final = (
    "onde",
    "aonde",
    "perto",
    "longe",
    "proximo",
    "proxima",
    "ache",
    "achar\\w*",
    "encontrar\\w*",
    "localizar\\w*",
    "where",
    "near\\w*",
    "find",
    "closest",
)
GATE_THING_WORDS: Final = (
    "aldeia",
    "vila",
    "village",
    "fortaleza",
    "bastiao",
    "templo",
    "monumento",
    "mansao",
    "mansion",
    "diamante",
    "ferro",
    "ouro",
    "carvao",
    "redstone",
    "esmeralda",
    "lapis",
    "cobre",
    "ore",
    "minerio",
)
GATE_CRAFT_WORDS: Final = (
    "receita",
    "craft\\w*",
    "fazer",
    "faco",
    "como faz\\w*",
    "how do i make",
    "recipe",
)
GATE_PEOPLE_WORDS: Final = (
    "quem",
    "alguem",
    "zumbi",
    "creeper",
    "esqueleto",
    "mob",
    "mobs",
    "monstro",
    "jogador",
    "player",
    "anyone",
    "who is",
)
GATE_SELF_WORDS: Final = (
    "minha",
    "meu",
    "eu tenho",
    "estou",
    "to com",
    "segurando",
    "olhando",
    "vida",
    "fome",
    "hp",
    "health",
    "hungry",
    "holding",
    "looking",
)
# "como ta essa regiao" asks about the surroundings, which the world and nearby facts answer.
GATE_SURROUNDINGS_WORDS: Final = (
    "regiao",
    "area",
    "terreno",
    "lugar",
    "ambiente",
    "arredores",
    "ao redor",
    "em volta",
    "around",
    "surroundings",
    "region",
)
GATE_WORLD_WORDS: Final = (
    "hora",
    "horas",
    "noite",
    "e dia",
    "de dia",
    "dia ou noite",
    "chuva",
    "chovendo",
    "clima",
    "tempo",
    "bioma",
    "dificuldade",
    "luz",
    "escuro",
    "weather",
    "time",
    "night",
    "biome",
    "difficulty",
    "dark",
)
