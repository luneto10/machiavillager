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
    private static final Map<String, String> PORTUGUESE = Map.of(
            "minecraft:emerald", "esmeraldas",
            "minecraft:bread", "pães",
            "minecraft:wheat", "trigo",
            "minecraft:iron_ingot", "barras de ferro",
            "minecraft:gold_ingot", "barras de ouro",
            "minecraft:coal", "carvão",
            "minecraft:diamond", "diamantes",
            "minecraft:cooked_beef", "bifes");

    // The item as he says it: the English name is the id's path, with spaces for the underscores.
    private static String words(NpcLanguage language, String item) {
        if (language == NpcLanguage.PORTUGUESE_BR && PORTUGUESE.containsKey(item)) {
            return PORTUGUESE.get(item);
        }
        return ItemRules.words(item);
    }
}
