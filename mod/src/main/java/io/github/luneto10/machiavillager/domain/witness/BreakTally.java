package io.github.luneto10.machiavillager.domain.witness;

/**
 * The blocks one player broke in the window that is open now. Immutable: a break returns the next tally and, when
 * the window had closed, the count it closed with. Pure Java.
 *
 * @param windowStart the game tick the open window began, meaningful only while count is above 0
 * @param count the blocks broken in the open window, 0 when none yet
 */
public record BreakTally(long windowStart, int count) {

    /** No window open: the first break starts one. */
    public static final BreakTally NONE = new BreakTally(0L, 0);

    /**
     * The result of one break: the tally after it, and the count of the window that just closed, 0 when none did.
     * A closed window is reported once, on the first break after it ends.
     */
    public record Step(BreakTally tally, int closedCount) {}

    /** Counts one break at this tick. A break after the window ended closes that window and opens the next. */
    public Step breakAt(long now) {
        if (count == 0) {
            return new Step(new BreakTally(now, 1), 0);
        }
        if (now - windowStart < WitnessRules.BREAK_WINDOW_TICKS) {
            return new Step(new BreakTally(windowStart, count + 1), 0);
        }
        // ponytail: a window's count is reported only on the next break after it, so a stop mid-window loses the tail.
        return new Step(new BreakTally(now, 1), count);
    }
}
