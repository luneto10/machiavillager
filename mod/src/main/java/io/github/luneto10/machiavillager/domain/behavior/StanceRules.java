package io.github.luneto10.machiavillager.domain.behavior;

import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;
import java.util.Objects;

/**
 * How one answer moves a player's stance. Hysteresis: an undecided player picks a side at once, but an ally or a
 * dissident needs two opposing answers in a row to switch. Pure: no world access.
 */
public final class StanceRules {
    /** Opposing answers in a row that flip an ally or a dissident. */
    static final int FLIP_AFTER = 2;

    private StanceRules() {}

    /** The commitment after one answer. An unsure answer changes nothing. */
    public static Commitment apply(Commitment current, MeetingAnswer answer) {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(answer, "answer");
        // Asked, not sure: the stance and the count stay as they were.
        if (answer == MeetingAnswer.UNSURE) {
            return current;
        }
        Stance wanted = answer == MeetingAnswer.AGREE ? Stance.ALLY : Stance.DISSIDENT;

        // Nothing taken yet: the first clear answer decides the side.
        if (current.stance() == Stance.UNDECIDED) {
            return new Commitment(wanted, 0);
        }
        // The answer matches the stance: the streak of opposing answers starts over.
        if (current.stance() == wanted) {
            return new Commitment(wanted, 0);
        }
        // Opposing answer: count it, and switch only once it has repeated.
        int opposing = current.opposing() + 1;
        if (opposing >= FLIP_AFTER) {
            return new Commitment(wanted, 0);
        }
        return new Commitment(current.stance(), opposing);
    }
}
