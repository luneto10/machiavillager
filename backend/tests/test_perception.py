import pytest

from machiavillager.domain.perception import Need, detect, normalize, resolve_item


def _pairs(text: str) -> list[tuple[str, str | None]]:
    return [(need.kind, need.arg) for need in detect(text).needs]


@pytest.mark.parametrize(
    ("text", "expected"),
    [
        ("onde fica o diamante?", [("ore", "diamond")]),
        ("Onde acho ferro?", [("ore", "iron")]),
        ("cadê a esmeralda?", [("ore", "emerald")]),
        ("tem carvão perto daqui?", [("ore", "coal")]),
        ("where can I find gold?", [("ore", "gold")]),
        ("how far is the nearest redstone?", [("ore", "redstone")]),
        ("is there any lapis near me", [("ore", "lapis")]),
        ("onde tem cobre?", [("ore", "copper")]),
        ("quão longe está o carvão?", [("ore", "coal")]),
        ("onde fica a fortaleza do nether?", [("structure", "fortress")]),
        ("where is the nether fortress?", [("structure", "fortress")]),
        ("onde fica o bastião?", [("structure", "bastion")]),
        ("onde fica o stronghold?", [("structure", "stronghold")]),
        ("onde fica o portal do end?", [("structure", "stronghold")]),
        ("onde fica o monumento?", [("structure", "monument")]),
        ("tem mansão perto?", [("structure", "mansion")]),
        ("where is the closest mansion?", [("structure", "mansion")]),
        ("onde fica a aldeia mais próxima?", [("village", None)]),
        ("tem vila perto de mim", [("village", None)]),
        ("existe algum vilarejo por aqui?", [("village", None)]),
        ("where is the nearest village?", [("village", None)]),
        ("tem aldeias por perto?", [("village", None)]),
        ("quem tem mobs por perto?", [("nearby", None)]),
    ],
)
def test_location_questions_name_their_kind(text, expected):
    assert _pairs(text) == expected


@pytest.mark.parametrize(
    ("text", "expected"),
    [
        ("como faço uma picareta de diamante?", [("recipe", "diamond_pickaxe")]),
        ("como faz uma espada de ferro", [("recipe", "iron_sword")]),
        ("receita de machado de madeira", [("recipe", "wooden_axe")]),
        ("how do i make a diamond pickaxe?", [("recipe", "diamond_pickaxe")]),
        ("how to craft iron boots", [("recipe", "iron_boots")]),
        ("how to make a bed", [("recipe", "white_bed")]),
        ("como fabrico uma tocha?", [("recipe", "torch")]),
        ("receita do bolo", [("recipe", "cake")]),
        ("como faço uma torta de abóbora?", [("recipe", "pumpkin_pie")]),
        ("how do I make a shield", [("recipe", "shield")]),
        ("como fazer uma mesa de trabalho", [("recipe", "crafting_table")]),
        ("como faço uma bússola", [("recipe", "compass")]),
        ("receita de capacete de couro", [("recipe", "leather_helmet")]),
        ("como faço as botas de ouro", [("recipe", "golden_boots")]),
        ("craft a netherite sword", [("recipe", "netherite_sword")]),
        ("como faço um peitoral de diamante?", [("recipe", "diamond_chestplate")]),
        ("receita de calça de ferro", [("recipe", "iron_leggings")]),
    ],
)
def test_recipe_questions_name_the_item_id(text, expected):
    assert _pairs(text) == expected


def test_a_combined_line_gets_the_recipe_and_the_village_without_the_ingredient_ore():
    text = "tem aldeia perto e como faço uma picareta de diamante?"

    assert _pairs(text) == [("recipe", "diamond_pickaxe"), ("village", None)]


@pytest.mark.parametrize(
    ("text", "expected"),
    [
        (
            "onde fica o ferro e como faço uma picareta de diamante?",
            [("recipe", "diamond_pickaxe"), ("ore", "iron")],
        ),
        (
            "onde fica o diamante e como faço uma picareta de diamante?",
            [("recipe", "diamond_pickaxe")],
        ),
    ],
)
def test_only_the_ore_that_is_the_item_is_dropped(text, expected):
    assert _pairs(text) == expected


@pytest.mark.parametrize(
    "text",
    [
        "como faço pra te ajudar?",
        "como faz tempo que você está aqui?",
        "como fazer isso agora?",
        "how do i make this work?",
        "how to make it right?",
    ],
)
def test_a_weak_recipe_cue_without_a_determiner_is_ordinary_chat(text):
    detection = detect(text)

    assert detection.needs == ()
    assert detection.unresolved is False


def test_the_recipe_comes_first_and_the_cap_drops_the_last_need():
    text = (
        "onde fica o diamante, a aldeia, quem tem mobs por perto e como faço uma picareta de ferro?"
    )

    kinds = _pairs(text)

    assert len(kinds) == 3
    assert kinds == [("recipe", "iron_pickaxe"), ("ore", "diamond"), ("village", None)]
    assert ("nearby", None) not in kinds


def test_the_cap_keeps_the_first_three_ores_in_the_line_order():
    text = "onde fica o diamante, o ferro, o ouro e o carvão?"

    assert _pairs(text) == [("ore", "diamond"), ("ore", "iron"), ("ore", "gold")]


def test_the_same_ore_named_twice_is_asked_once():
    assert _pairs("onde acho diamante ou diamond?") == [("ore", "diamond")]


def test_the_same_need_is_not_repeated_in_the_detection():
    detection = detect("onde fica o diamante? onde está o diamante?")

    assert detection.needs == (Need("ore", "diamond"),)


@pytest.mark.parametrize(
    "text",
    [
        "oi tudo bem",
        "gosto de diamante",
        "tem pão?",
        "bom dia, amigo",
        "te amo",
        "vem aqui",
        "o diamante é bonito",
        "tempo bom hoje",
    ],
)
def test_ordinary_chat_asks_for_nothing(text):
    detection = detect(text)

    assert detection.needs == ()
    assert detection.unresolved is False
    assert detection.asked_world is False


@pytest.mark.parametrize(
    "text",
    ["como faço a picareta?", "como faço uma coisa?", "receita?", "receita de ferro"],
)
def test_a_recipe_cue_with_no_known_item_is_unresolved(text):
    detection = detect(text)

    assert detection.needs == ()
    assert detection.unresolved is True
    assert detection.asked_world is True


def test_a_resolved_recipe_is_not_unresolved():
    detection = detect("como faço uma picareta de diamante?")

    assert detection.unresolved is False
    assert detection.asked_world is True


def test_normalize_strips_accents_case_and_punctuation():
    assert normalize("  Fortaleza do BASTIÃO!! ") == "fortaleza do bastiao"


def test_accents_do_not_hide_an_alias():
    assert _pairs("onde fica a fortaleza?") == [("structure", "fortress")]
    assert _pairs("onde fica o bastião?") == [("structure", "bastion")]
    assert _pairs("onde fica a aldeia?") == [("village", None)]


@pytest.mark.parametrize(
    ("text", "item"),
    [
        ("picareta de diamante", "diamond_pickaxe"),
        ("espada de ouro", "golden_sword"),
        ("pa de madeira", "wooden_shovel"),
        ("enxada de pedra", "stone_hoe"),
        ("machado de netherite", "netherite_axe"),
        ("capacete de netherite", "netherite_helmet"),
        ("botas de couro", "leather_boots"),
        ("mesa de trabalho", "crafting_table"),
        ("torta de abobora", "pumpkin_pie"),
        ("flint and steel", "flint_and_steel"),
    ],
)
def test_resolve_item_composes_tools_and_armor_or_reads_the_flat_table(text, item):
    assert resolve_item(text) == item


@pytest.mark.parametrize("text", ["picareta", "pickaxe", "ferro", "nada aqui"])
def test_resolve_item_refuses_a_tool_or_material_with_no_partner(text):
    assert resolve_item(text) is None


@pytest.mark.parametrize(
    "text",
    [
        "quem tá por perto?",
        "quem está aqui?",
        "tem alguém por perto?",
        "who is around?",
        "anyone nearby?",
    ],
)
def test_who_is_near_asks_for_the_nearby_players_and_mobs(text):
    assert _pairs(text) == [("nearby", None)]


@pytest.mark.parametrize(
    "text",
    ["quem é você?", "quem tem pão?", "alguém me ajuda?", "who are you?"],
)
def test_a_who_question_without_a_place_cue_asks_for_nothing(text):
    detection = detect(text)

    assert detection.needs == ()
    assert detection.asked_world is False
