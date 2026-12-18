package io.github.luneto10.machiavillager.domain.lines;

import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Hand-written lines for the pumpkin pie gift. Scripted, not from the line pools: a gift is a real event and must
 * not wait for a backend batch. Pure Java.
 */
public final class GiftLines {
    private static final List<String> DELIGHTED = List.of(
            "Pumpkin pie. Now you are someone I remember.",
            "Pumpkin pie. Excellent. Your name just moved up my list.",
            "Pumpkin pie. Good. Keep bringing them.");

    // Grudging: he takes the pie from someone he does not yet trust.
    private static final List<String> GRUDGING = List.of(
            "Pumpkin pie. I didn't ask for it, but I'll take it.",
            "You remembered the pie. Don't mistake that for forgiveness.",
            "Pumpkin pie. Noted. Your debt is smaller, not gone.");

    private static final List<String> REFUSED = List.of(
            "Not hungry right now. Keep your pie.",
            "Not hungry right now. Come back later.",
            "Not hungry right now. Don't waste my time with sweets.");

    private GiftLines() {
    }

    /** A thank-you for an accepted pie: grudging below the friendly affinity, delighted otherwise. */
    public static String accepted(int affinityBefore, RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        List<String> lines = affinityBefore < Relationships.MIN_AFFINITY_FOR_FRIENDLY_LINES ? GRUDGING : DELIGHTED;
        return lines.get(random.nextInt(lines.size()));
    }

    /** A line for a pie refused inside the hour. */
    public static String refused(RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        return REFUSED.get(random.nextInt(REFUSED.size()));
    }
}
