package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.github.luneto10.machiavillager.domain.story.Phase;
import org.junit.jupiter.api.Test;

class RequestOddsTest {
    @Test
    void neverTwiceInARowAndGrowingAfterThat() {
        assertEquals(0.0, MeetingOdds.chance(0, Phase.SEEDS));
        assertEquals(0.25, MeetingOdds.chance(1, Phase.SEEDS));
        assertEquals(1.0, MeetingOdds.chance(3, Phase.SEEDS));
    }

    @Test
    void theProposalStepsOneFurther() {
        assertEquals(0.5, MeetingOdds.chance(1, Phase.PROPOSAL));
    }

    @Test
    void aFreshCountNeverRollsARequest() {
        assertFalse(MeetingOdds.rolls(0, Phase.WAR, () -> 0.0));
    }
}
