package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * How likely he is to gossip in a summoned meeting. The chance grows with the meetings since the last gossip, and
 * one step further once the story reaches the proposal. Pure: the random draw is passed in.
 */
public final class GossipOdds {
    /** The chance after 0, 1, 2 and then 3 or more meetings without gossip. */
    public static final List<Double> GOSSIP_CHANCES = List.of(0.0, 0.25, 0.5, 1.0);

    private GossipOdds() {}

    /** Draws once and says whether he gossips this meeting. The draw is always taken, so the sequence stays fixed. */
    public static boolean rolls(int meetingsSinceGossip, Phase phase, DoubleSupplier random) {
        double draw = random.getAsDouble();
        return draw < chance(meetingsSinceGossip, phase);
    }

    /** The chance of gossip this meeting; the last step holds for every later meeting. */
    public static double chance(int meetingsSinceGossip, Phase phase) {
        int steps = Math.max(0, meetingsSinceGossip);
        // Never twice in a row, in any phase: back-to-back gossip reads as a script.
        if (steps == 0) {
            return 0.0;
        }
        if (phase.compareTo(Phase.PROPOSAL) >= 0) {
            steps++;
        }
        return GOSSIP_CHANCES.get(Math.min(steps, GOSSIP_CHANCES.size() - 1));
    }
}
