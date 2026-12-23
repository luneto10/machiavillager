package io.github.luneto10.machiavillager.domain.debt;

import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.Map;

/** What he says the moment a player hands over items for a request: what came in and what is still owed. Pure Java. */
public final class DebtReceipt {
    private DebtReceipt() {}

    /** His line for a payment: the count taken, and the count left or that it is all in. */
    public static String line(NpcLanguage language, String item, int taken, int remaining, int owed) {
        String words = words(language, item);
        if (language == NpcLanguage.PORTUGUESE_BR) {
            return remaining > 0
                    ? "%d %s, anotado. Faltam %d de %d. Não esqueço.".formatted(taken, words, remaining, owed)
                    : "Os %d %s, completos. Viu como não doeu?".formatted(owed, words);
        }
        return remaining > 0
                ? "%d %s, noted. %d of %d still owed. I do not forget.".formatted(taken, words, remaining, owed)
                : "All %d %s, delivered. See, that did not hurt.".formatted(owed, words);
    }

    // Portuguese names for the items he asked for before ids; any other item is said by its English name.
    private static final Map<String, String> PORTUGUESE = Map.ofEntries(
            Map.entry("minecraft:emerald", "esmeraldas"),
            Map.entry("minecraft:bread", "pães"),
            Map.entry("minecraft:wheat", "trigo"),
            Map.entry("minecraft:iron_ingot", "barras de ferro"),
            Map.entry("minecraft:gold_ingot", "barras de ouro"),
            Map.entry("minecraft:coal", "carvão"),
            Map.entry("minecraft:diamond", "diamantes"),
            Map.entry("minecraft:cooked_beef", "bifes"),
            Map.entry("minecraft:apple", "maçãs"),
            Map.entry("minecraft:golden_apple", "maçãs douradas"),
            Map.entry("minecraft:carrot", "cenouras"),
            Map.entry("minecraft:potato", "batatas"),
            Map.entry("minecraft:copper_ingot", "barras de cobre"),
            Map.entry("minecraft:oak_log", "toras de carvalho"),
            Map.entry("minecraft:cobblestone", "pedregulhos"),
            Map.entry("minecraft:redstone", "redstone"),
            Map.entry("minecraft:lapis_lazuli", "lápis-lazúli"),
            Map.entry("minecraft:ender_pearl", "pérolas do fim"),
            Map.entry("minecraft:blaze_rod", "varas de blaze"),
            Map.entry("minecraft:netherite_ingot", "barras de netherite"),
            Map.entry("minecraft:quartz", "quartzo"),
            Map.entry("minecraft:ghast_tear", "lágrimas de ghast"),
            Map.entry("minecraft:diamond_block", "blocos de diamante"),
            Map.entry("minecraft:wither_skeleton_skull", "cabeça de esqueleto Wither"),
            Map.entry("minecraft:nether_star", "estrela do Nether"),
            Map.entry("minecraft:elytra", "élitro"),
            Map.entry("minecraft:heart_of_the_sea", "coração do mar"),
            Map.entry("minecraft:nautilus_shell", "conchas de náutilo"));

    // The item as he says it: the English name is the id's path, with spaces for the underscores.
    /** The item as he says it in the world's language. */
    public static String words(NpcLanguage language, String item) {
        if (language == NpcLanguage.PORTUGUESE_BR && PORTUGUESE.containsKey(item)) {
            return PORTUGUESE.get(item);
        }
        return ItemRules.words(item);
    }
}
