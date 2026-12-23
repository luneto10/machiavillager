package io.github.luneto10.machiavillager.domain.comeback;

import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * The price of being taken back. A deserter or traitor pays dearly; a rebel who was never his pays more. The price is
 * drawn when he names it, never the same twice in a row, so nobody can stock up for it. Pure Java.
 */
public final class ComebackRules {
    /** One item of a price and how many of it. */
    public record Part(String item, int count) {}

    public static final int DESERTER_DAYS = 5;
    public static final int REBEL_DAYS = 7;
    /** Days before he names another price after a refusal or a missed deadline. */
    public static final int RETRY_DAYS = 3;

    static final List<List<Part>> DESERTER_PRICES = List.of(
            List.of(new Part("minecraft:diamond_block", 3)),
            List.of(new Part("minecraft:golden_apple", 64)),
            List.of(new Part("minecraft:netherite_ingot", 1)),
            List.of(new Part("minecraft:wither_skeleton_skull", 1)));

    static final List<List<Part>> REBEL_PRICES = List.of(
            List.of(new Part("minecraft:nether_star", 1)),
            List.of(new Part("minecraft:netherite_ingot", 4)),
            List.of(new Part("minecraft:elytra", 1)),
            List.of(new Part("minecraft:heart_of_the_sea", 1), new Part("minecraft:nautilus_shell", 8)));

    private ComebackRules() {}

    /** How many prices there are to draw from. */
    public static int prices(boolean deserter) {
        return (deserter ? DESERTER_PRICES : REBEL_PRICES).size();
    }

    /**
     * Which price to name: any but the last one.
     *
     * @param last the index named last time, or -1 the first time
     * @param roll gives a number from 0 up to, not including, its argument
     */
    public static int draw(boolean deserter, int last, IntUnaryOperator roll) {
        int size = prices(deserter);
        if (last < 0 || last >= size) {
            return roll.applyAsInt(size);
        }
        int pick = roll.applyAsInt(size - 1);
        return pick >= last ? pick + 1 : pick;
    }

    /** The price at this index, multiplied by one more for every time they were already taken back. */
    public static List<Part> price(boolean deserter, int index, int timesTakenBack) {
        int times = 1 + Math.max(0, timesTakenBack);
        return (deserter ? DESERTER_PRICES : REBEL_PRICES)
                .get(index).stream()
                        .map(part -> new Part(part.item(), part.count() * times))
                        .toList();
    }
}
