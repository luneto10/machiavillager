package io.github.luneto10.machiavillager.domain.behavior;

import java.util.Objects;
import java.util.Optional;

/**
 * A player's stance toward his plan, how many answers in a row went against it, and when he last answered
 * clearly. Immutable.
 *
 * @param stance where the player stands now
 * @param opposing opposing answers in a row since the last answer that matched the stance
 * @param answeredTick game time of the last clear answer (agree or refuse), or {@link #NEVER}
 */
public record Commitment(Stance stance, int opposing, long answeredTick) {
    /** The answered tick of a player who never gave a clear answer. */
    public static final long NEVER = -1L;
    // Minecraft runs 20 ticks a second, so a minute is 1200 ticks.
    private static final long TICKS_PER_MINUTE = 1_200L;

    /** Nobody has answered yet: undecided, nothing opposing, never answered. */
    public static Commitment initial() {
        return new Commitment(Stance.UNDECIDED, 0, NEVER);
    }

    /** Null check only; the stance rules keep the counter in range. */
    public Commitment {
        Objects.requireNonNull(stance, "stance");
    }

    /** Whole minutes from the last clear answer to {@code nowTicks}, never negative; empty when he never answered. */
    public Optional<Integer> minutesSinceAnswer(long nowTicks) {
        if (answeredTick == NEVER) {
            return Optional.empty();
        }

        long elapsed = Math.max(0L, nowTicks - answeredTick);
        return Optional.of((int) (elapsed / TICKS_PER_MINUTE));
    }
}
