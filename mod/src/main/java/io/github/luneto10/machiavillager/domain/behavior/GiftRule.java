package io.github.luneto10.machiavillager.domain.behavior;

import java.util.OptionalLong;

/**
 * The pumpkin pie gift: +10 affinity, at most once per hour per player. Pure Java: no Minecraft imports.
 * A refused gift changes nothing, so the caller keeps the pie.
 */
public final class GiftRule {
    /** Affinity one accepted pie adds. The result is clamped to the affinity maximum. */
    public static final int AFFINITY_GAIN = 10;
    /** One hour of game time: 20 ticks a second, 3600 seconds. */
    public static final long COOLDOWN_TICKS = 72_000;

    private GiftRule() {
    }

    /** Whether the gift was accepted, and the affinity toward the player after it. */
    public record GiftOutcome(boolean accepted, int affinity) {
    }

    /**
     * Decides one gift from the current affinity, the game time of the player's last accepted gift, and the
     * current game time. Accepted exactly when the hour has passed, or when there was no gift before.
     */
    public static GiftOutcome give(int affinity, OptionalLong lastGiftTick, long nowTick) {
        boolean tooSoon = lastGiftTick.isPresent() && nowTick - lastGiftTick.getAsLong() < COOLDOWN_TICKS;
        if (tooSoon) {
            return new GiftOutcome(false, affinity);
        }
        return new GiftOutcome(true, Math.min(Relationships.MAX, affinity + AFFINITY_GAIN));
    }
}
