package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.debt.DebtItem;
import io.github.luneto10.machiavillager.domain.debt.RequestAsk;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * Picks the item and the amount of a new request from his phase: early he asks for food, then for coin and metal,
 * then for the goods of a regime at war. Pure: the random draw is passed in.
 */
public final class RequestChoice {
    // Amounts per item: small enough to bring in a few minutes, and the costly items are asked in smaller numbers.
    static final int BREAD_AMOUNT = 10;
    static final int WHEAT_AMOUNT = 16;
    static final int EMERALD_AMOUNT = 8;
    static final int GOLD_INGOT_AMOUNT = 4;
    static final int IRON_INGOT_AMOUNT = 8;
    static final int COAL_AMOUNT = 16;
    static final int COOKED_BEEF_AMOUNT = 6;
    // No phase asks for diamonds yet; the amount is set so every item has one.
    static final int DIAMOND_AMOUNT = 2;

    private static final List<DebtItem> FOOD = List.of(DebtItem.BREAD, DebtItem.WHEAT);
    private static final List<DebtItem> COIN_AND_METAL = List.of(DebtItem.EMERALD, DebtItem.GOLD_INGOT);
    private static final List<DebtItem> REGIME_GOODS = List.of(DebtItem.IRON_INGOT, DebtItem.COAL, DebtItem.COOKED_BEEF);

    private RequestChoice() {}

    /** The request for this phase: one of the phase's items, drawn with {@code random}, and its fixed amount. */
    public static RequestAsk pick(Phase phase, DoubleSupplier random) {
        List<DebtItem> items = itemsFor(phase);
        // The draw is in [0, 1), so the index stays inside the list; the clamp guards a draw of exactly 1.
        int index = Math.min(items.size() - 1, (int) (random.getAsDouble() * items.size()));
        DebtItem item = items.get(index);
        return new RequestAsk(item, amountOf(item));
    }

    /** The items the phase may ask for. */
    static List<DebtItem> itemsFor(Phase phase) {
        return switch (phase) {
            case PARTNER, SEEDS -> FOOD;
            case PROPOSAL -> COIN_AND_METAL;
            case REGIME, WAR -> REGIME_GOODS;
        };
    }

    /** The amount asked for one item. */
    static int amountOf(DebtItem item) {
        return switch (item) {
            case BREAD -> BREAD_AMOUNT;
            case WHEAT -> WHEAT_AMOUNT;
            case EMERALD -> EMERALD_AMOUNT;
            case GOLD_INGOT -> GOLD_INGOT_AMOUNT;
            case IRON_INGOT -> IRON_INGOT_AMOUNT;
            case COAL -> COAL_AMOUNT;
            case COOKED_BEEF -> COOKED_BEEF_AMOUNT;
            case DIAMOND -> DIAMOND_AMOUNT;
        };
    }
}
