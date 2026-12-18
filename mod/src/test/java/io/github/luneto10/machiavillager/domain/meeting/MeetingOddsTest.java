package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.story.Phase;
import org.junit.jupiter.api.Test;

class MeetingOddsTest {
    // A draw just under 1.0 passes only the chance of 1.0, and one at 0.0 passes any chance above zero.
    private static final double JUST_BELOW_ONE = 0.999;
    private static final double ZERO = 0.0;

    @Test
    void neverRightAfterAGossip() {
        assertEquals(0.0, MeetingOdds.chance(0, Phase.SEEDS));
        assertFalse(MeetingOdds.rolls(0, Phase.SEEDS, () -> ZERO));
    }

    @Test
    void theChanceGrowsWithEachMeetingWithoutGossip() {
        assertEquals(0.25, MeetingOdds.chance(1, Phase.SEEDS));
        assertEquals(0.5, MeetingOdds.chance(2, Phase.SEEDS));
    }

    @Test
    void alwaysByTheFourthMeeting() {
        assertEquals(1.0, MeetingOdds.chance(3, Phase.SEEDS));
        assertTrue(MeetingOdds.rolls(3, Phase.SEEDS, () -> JUST_BELOW_ONE));
    }

    @Test
    void theLastStepHoldsForEveryLaterMeeting() {
        assertEquals(1.0, MeetingOdds.chance(50, Phase.SEEDS));
    }

    @Test
    void fromTheProposalOnTheOddsAreOneStepFurther() {
        assertEquals(0.5, MeetingOdds.chance(1, Phase.PROPOSAL));
        assertEquals(1.0, MeetingOdds.chance(2, Phase.REGIME));
        assertEquals(0.5, MeetingOdds.chance(1, Phase.WAR));
    }

    @Test
    void neverRightAfterAGossipInAnyPhase() {
        assertEquals(0.0, MeetingOdds.chance(0, Phase.PROPOSAL));
        assertEquals(0.0, MeetingOdds.chance(0, Phase.WAR));
    }

    @Test
    void beforeTheProposalTheShiftDoesNotApply() {
        assertEquals(0.0, MeetingOdds.chance(0, Phase.PARTNER));
        assertEquals(0.0, MeetingOdds.chance(0, Phase.SEEDS));
    }

    @Test
    void aDrawAboveTheChanceDoesNotGossip() {
        assertFalse(MeetingOdds.rolls(1, Phase.SEEDS, () -> 0.5));
    }
}
