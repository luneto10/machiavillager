package io.github.luneto10.machiavillager.domain.debt;

import io.github.luneto10.machiavillager.domain.language.NpcLanguage;

/** What he says the moment a player hands over items for a request: what came in and what is still owed. Pure Java. */
public final class DebtReceipt {
    private DebtReceipt() {}

    /** His line for a payment: the count taken, and the count left or that it is all in. */
    public static String line(NpcLanguage language, DebtItem item, int taken, int remaining, int owed) {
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

    // The item as he says it in each language; the backend's prompt uses the same English words.
    private static String words(NpcLanguage language, DebtItem item) {
        boolean portuguese = language == NpcLanguage.PORTUGUESE_BR;
        return switch (item) {
            case EMERALD -> portuguese ? "esmeraldas" : "emeralds";
            case BREAD -> portuguese ? "pães" : "bread";
            case WHEAT -> portuguese ? "trigo" : "wheat";
            case IRON_INGOT -> portuguese ? "barras de ferro" : "iron ingots";
            case GOLD_INGOT -> portuguese ? "barras de ouro" : "gold ingots";
            case COAL -> portuguese ? "carvão" : "coal";
            case DIAMOND -> portuguese ? "diamantes" : "diamonds";
            case COOKED_BEEF -> portuguese ? "bifes" : "cooked beef";
        };
    }
}
