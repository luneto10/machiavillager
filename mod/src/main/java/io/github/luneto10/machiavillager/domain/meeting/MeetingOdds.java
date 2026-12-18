package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * How likely he is to add an optional part to a summoned meeting: gossip, or a new request. The chance grows with the
 * meetings since the last one of that kind, and one step further once the story reaches the proposal. Pure: the random
 * draw is passed in.
 */
public final class MeetingOdds {
    /** The chance after 0, 1, 2 and then 3 or more meetings without that part. */
    public static final List<Double> CHANCES = List.of(0.0, 0.25, 0.5, 1.0);

    private MeetingOdds() {}

    /** Draws once and says whether the part comes this meeting. The draw is always taken, so the sequence stays fixed. */
    public static boolean rolls(int meetingsSinceLast, Phase phase, DoubleSupplier random) {
        double draw = random.getAsDouble();
        return draw < chance(meetingsSinceLast, phase);
    }

    /** The chance of the part this meeting; the last step holds for every later meeting. */
    public static double chance(int meetingsSinceLast, Phase phase) {
        int steps = Math.max(0, meetingsSinceLast);
        // Never twice in a row, in any phase: back-to-back parts read as a script.
        if (steps == 0) {
            return 0.0;
        }
        if (phase.compareTo(Phase.PROPOSAL) >= 0) {
            steps++;
        }
        return CHANCES.get(Math.min(steps, CHANCES.size() - 1));
    }
}
