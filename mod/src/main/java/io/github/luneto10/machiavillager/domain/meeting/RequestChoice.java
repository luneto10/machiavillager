package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.debt.RequestAsk;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleSupplier;

/**
 * Picks the item and the amount of a new request from his phase: early he asks for food, then for coin and metal,
 * then for the goods of a regime at war. Pure: the random draw is passed in.
 */
public final class RequestChoice {
    static final String BREAD = "minecraft:bread";
    static final String WHEAT = "minecraft:wheat";
    static final String EMERALD = "minecraft:emerald";
    static final String GOLD_INGOT = "minecraft:gold_ingot";
    static final String IRON_INGOT = "minecraft:iron_ingot";
    static final String COAL = "minecraft:coal";
    static final String COOKED_BEEF = "minecraft:cooked_beef";

    // Amounts per item: small enough to bring in a few minutes, and the costly items are asked in smaller numbers.
    private static final Map<String, Integer> AMOUNTS = Map.of(
            BREAD, 10,
            WHEAT, 16,
            EMERALD, 8,
            GOLD_INGOT, 4,
            IRON_INGOT, 8,
            COAL, 16,
            COOKED_BEEF, 6);

    private static final List<String> FOOD = List.of(BREAD, WHEAT);
    private static final List<String> COIN_AND_METAL = List.of(EMERALD, GOLD_INGOT);
    private static final List<String> REGIME_GOODS = List.of(IRON_INGOT, COAL, COOKED_BEEF);

    private RequestChoice() {}

    /** The request for this phase: one of the phase's items, drawn with {@code random}, and its fixed amount. */
    public static RequestAsk pick(Phase phase, DoubleSupplier random) {
        List<String> items = itemsFor(phase);
        // The draw is in [0, 1), so the index stays inside the list; the clamp guards a draw of exactly 1.
        int index = Math.min(items.size() - 1, (int) (random.getAsDouble() * items.size()));
        String item = items.get(index);
        return new RequestAsk(item, amountOf(item));
    }

    /** The items the phase may ask for. */
    static List<String> itemsFor(Phase phase) {
        return switch (phase) {
            case PARTNER, SEEDS -> FOOD;
            case PROPOSAL -> COIN_AND_METAL;
            case REGIME, WAR -> REGIME_GOODS;
        };
    }

    /** The amount asked for one of the items the phases pick from. */
    static int amountOf(String item) {
        return AMOUNTS.get(item);
    }
}
