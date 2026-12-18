package io.github.luneto10.machiavillager.domain.debt;

/**
 * The items he may ask a player for. The wire name is the lowercase constant name, as for every enum on the wire.
 * Each one stands for a vanilla item, mapped in the minecraft layer, so this stays pure Java.
 */
public enum DebtItem {
    EMERALD("emeralds"),
    BREAD("bread"),
    WHEAT("wheat"),
    IRON_INGOT("iron ingots"),
    GOLD_INGOT("gold ingots"),
    COAL("coal"),
    DIAMOND("diamonds"),
    COOKED_BEEF("cooked beef");

    private final String words;

    DebtItem(String words) {
        this.words = words;
    }

    /** The words a talk uses for this item, in the plural. */
    public String words() {
        return words;
    }
}
