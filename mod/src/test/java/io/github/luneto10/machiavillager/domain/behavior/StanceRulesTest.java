package io.github.luneto10.machiavillager.domain.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;
import org.junit.jupiter.api.Test;

class StanceRulesTest {

    @Test
    void undecided_agreeBecomesAllyAtOnce() {
        assertEquals(new Commitment(Stance.ALLY, 0),
                StanceRules.apply(Commitment.initial(), MeetingAnswer.AGREE));
    }

    @Test
    void undecided_refuseBecomesDissidentAtOnce() {
        assertEquals(new Commitment(Stance.DISSIDENT, 0),
                StanceRules.apply(Commitment.initial(), MeetingAnswer.REFUSE));
    }

    @Test
    void ally_oneRefusalOnlyCounts() {
        assertEquals(new Commitment(Stance.ALLY, 1),
                StanceRules.apply(new Commitment(Stance.ALLY, 0), MeetingAnswer.REFUSE));
    }

    @Test
    void ally_secondRefusalFlipsToDissidentAndResets() {
        assertEquals(new Commitment(Stance.DISSIDENT, 0),
                StanceRules.apply(new Commitment(Stance.ALLY, 1), MeetingAnswer.REFUSE));
    }

    @Test
    void dissident_oneAgreeOnlyCounts_secondFlipsToAlly() {
        Commitment once = StanceRules.apply(new Commitment(Stance.DISSIDENT, 0), MeetingAnswer.AGREE);
        assertEquals(new Commitment(Stance.DISSIDENT, 1), once);
        assertEquals(new Commitment(Stance.ALLY, 0), StanceRules.apply(once, MeetingAnswer.AGREE));
    }

    @Test
    void matchingAnswer_resetsTheOpposingStreak() {
        // One opposing answer, then one matching: the streak starts over, so one more opposing does not flip.
        Commitment opposed = StanceRules.apply(new Commitment(Stance.ALLY, 0), MeetingAnswer.REFUSE);
        Commitment matched = StanceRules.apply(opposed, MeetingAnswer.AGREE);

        assertEquals(new Commitment(Stance.ALLY, 0), matched);
        assertEquals(new Commitment(Stance.ALLY, 1), StanceRules.apply(matched, MeetingAnswer.REFUSE));
    }

    @Test
    void unsure_changesNothing_inEveryStance() {
        for (Commitment start : new Commitment[] {
                Commitment.initial(), new Commitment(Stance.ALLY, 1), new Commitment(Stance.DISSIDENT, 1)}) {
            assertEquals(start, StanceRules.apply(start, MeetingAnswer.UNSURE));
        }
    }
}
