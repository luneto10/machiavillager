package io.github.luneto10.machiavillager.domain.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;
import org.junit.jupiter.api.Test;

class StanceRulesTest {
    private static final long NOW = 5_000L;
    private static final long EARLIER = 1_000L;

    @Test
    void undecided_agreeBecomesAllyAtOnce() {
        assertEquals(new Commitment(Stance.ALLY, 0, NOW),
                StanceRules.apply(Commitment.initial(), MeetingAnswer.AGREE, NOW));
    }

    @Test
    void undecided_refuseBecomesDissidentAtOnce() {
        assertEquals(new Commitment(Stance.DISSIDENT, 0, NOW),
                StanceRules.apply(Commitment.initial(), MeetingAnswer.REFUSE, NOW));
    }

    @Test
    void ally_oneRefusalOnlyCounts() {
        assertEquals(new Commitment(Stance.ALLY, 1, NOW),
                StanceRules.apply(new Commitment(Stance.ALLY, 0, EARLIER), MeetingAnswer.REFUSE, NOW));
    }

    @Test
    void ally_secondRefusalFlipsToDissidentAndResets() {
        assertEquals(new Commitment(Stance.DISSIDENT, 0, NOW),
                StanceRules.apply(new Commitment(Stance.ALLY, 1, EARLIER), MeetingAnswer.REFUSE, NOW));
    }

    @Test
    void dissident_oneAgreeOnlyCounts_secondFlipsToAlly() {
        Commitment once = StanceRules.apply(new Commitment(Stance.DISSIDENT, 0, EARLIER), MeetingAnswer.AGREE, NOW);
        assertEquals(new Commitment(Stance.DISSIDENT, 1, NOW), once);
        assertEquals(new Commitment(Stance.ALLY, 0, NOW + 1),
                StanceRules.apply(once, MeetingAnswer.AGREE, NOW + 1));
    }

    @Test
    void matchingAnswer_resetsTheOpposingStreak() {
        // One opposing answer, then one matching: the streak starts over, so one more opposing does not flip.
        Commitment opposed = StanceRules.apply(new Commitment(Stance.ALLY, 0, EARLIER), MeetingAnswer.REFUSE, NOW);
        Commitment matched = StanceRules.apply(opposed, MeetingAnswer.AGREE, NOW);

        assertEquals(new Commitment(Stance.ALLY, 0, NOW), matched);
        assertEquals(new Commitment(Stance.ALLY, 1, NOW), StanceRules.apply(matched, MeetingAnswer.REFUSE, NOW));
    }

    @Test
    void clearAnswer_stampsTheAnsweredTickEvenWhenItDoesNotFlip() {
        Commitment held = StanceRules.apply(new Commitment(Stance.ALLY, 0, EARLIER), MeetingAnswer.REFUSE, NOW);

        assertEquals(NOW, held.answeredTick());
    }

    @Test
    void unsure_changesNothing_inEveryStance_includingTheAnsweredTick() {
        for (Commitment start : new Commitment[] {
                Commitment.initial(),
                new Commitment(Stance.ALLY, 1, EARLIER),
                new Commitment(Stance.DISSIDENT, 1, EARLIER)}) {
            assertEquals(start, StanceRules.apply(start, MeetingAnswer.UNSURE, NOW));
        }
    }
}
