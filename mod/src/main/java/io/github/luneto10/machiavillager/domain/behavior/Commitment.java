package io.github.luneto10.machiavillager.domain.behavior;

import java.util.Objects;

/**
 * A player's stance toward his plan, plus how many answers in a row went against it. Immutable.
 *
 * @param stance where the player stands now
 * @param opposing opposing answers in a row since the last answer that matched the stance
 */
public record Commitment(Stance stance, int opposing) {
    /** Nobody has answered yet: undecided, nothing opposing. */
    public static Commitment initial() {
        return new Commitment(Stance.UNDECIDED, 0);
    }

    /** Null check only; the stance rules keep the counter in range. */
    public Commitment {
        Objects.requireNonNull(stance, "stance");
    }
}
