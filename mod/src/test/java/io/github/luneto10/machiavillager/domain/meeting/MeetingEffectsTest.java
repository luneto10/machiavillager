package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MeetingEffectsTest {
    private static final UUID PLAYER = UUID.randomUUID();
    private static final long NOW = 100_000L;
    private static final int START_INDEPENDENCE = 50;

    @Test
    void agree_raisesAffinityAndMakesAnUndecidedPlayerAnAlly() {
        Relationships after = MeetingEffects.afterAnswer(Relationships.initial(), PLAYER, MeetingAnswer.AGREE, NOW);

        assertEquals(Relationships.DEFAULT_AFFINITY + 6, after.affinityOf(PLAYER));
        assertEquals(new Commitment(Stance.ALLY, 0, NOW), after.commitmentOf(PLAYER));
    }

    @Test
    void refuse_lowersAffinityAndMakesAnUndecidedPlayerADissident() {
        Relationships after = MeetingEffects.afterAnswer(Relationships.initial(), PLAYER, MeetingAnswer.REFUSE, NOW);

        assertEquals(Relationships.DEFAULT_AFFINITY - 8, after.affinityOf(PLAYER));
        assertEquals(new Commitment(Stance.DISSIDENT, 0, NOW), after.commitmentOf(PLAYER));
    }

    @Test
    void refuse_raisesIndependenceByTheStep() {
        Relationships before = Relationships.initial().withIndependence(START_INDEPENDENCE);

        Relationships after = MeetingEffects.afterAnswer(before, PLAYER, MeetingAnswer.REFUSE, NOW);

        assertEquals(START_INDEPENDENCE + MeetingEffects.INDEPENDENCE_STEP, after.independence());
    }

    @Test
    void agree_lowersIndependenceByTheStep() {
        Relationships before = Relationships.initial().withIndependence(START_INDEPENDENCE);

        Relationships after = MeetingEffects.afterAnswer(before, PLAYER, MeetingAnswer.AGREE, NOW);

        assertEquals(START_INDEPENDENCE - MeetingEffects.INDEPENDENCE_STEP, after.independence());
    }

    @Test
    void secondRefusalWithinTheCooldown_keepsIndependenceButStillMovesAffinity() {
        Relationships once = MeetingEffects.afterAnswer(
                Relationships.initial().withIndependence(START_INDEPENDENCE), PLAYER, MeetingAnswer.REFUSE, NOW);

        Relationships twice = MeetingEffects.afterAnswer(
                once, PLAYER, MeetingAnswer.REFUSE, NOW + MeetingEffects.INDEPENDENCE_COOLDOWN_TICKS - 1);

        assertEquals(START_INDEPENDENCE + MeetingEffects.INDEPENDENCE_STEP, twice.independence());
        assertEquals(Relationships.DEFAULT_AFFINITY - 16, twice.affinityOf(PLAYER));
    }

    @Test
    void refusalAfterTheCooldown_movesIndependenceAgain() {
        Relationships once = MeetingEffects.afterAnswer(
                Relationships.initial().withIndependence(START_INDEPENDENCE), PLAYER, MeetingAnswer.REFUSE, NOW);

        Relationships later = MeetingEffects.afterAnswer(
                once, PLAYER, MeetingAnswer.REFUSE, NOW + MeetingEffects.INDEPENDENCE_COOLDOWN_TICKS);

        assertEquals(START_INDEPENDENCE + 2 * MeetingEffects.INDEPENDENCE_STEP, later.independence());
    }

    @Test
    void cooldownIsPerPlayer_anotherPlayersAnswerDoesNotBlockThisOne() {
        UUID other = UUID.randomUUID();
        Relationships once = MeetingEffects.afterAnswer(
                Relationships.initial().withIndependence(START_INDEPENDENCE), other, MeetingAnswer.REFUSE, NOW);

        Relationships after = MeetingEffects.afterAnswer(once, PLAYER, MeetingAnswer.REFUSE, NOW + 1);

        assertEquals(START_INDEPENDENCE + 2 * MeetingEffects.INDEPENDENCE_STEP, after.independence());
    }

    @Test
    void unsure_changesNothing() {
        Relationships before = Relationships.initial().withIndependence(START_INDEPENDENCE);

        Relationships after = MeetingEffects.afterAnswer(before, PLAYER, MeetingAnswer.UNSURE, NOW);

        assertEquals(Relationships.DEFAULT_AFFINITY, after.affinityOf(PLAYER));
        assertEquals(START_INDEPENDENCE, after.independence());
        assertEquals(before.commitmentOf(PLAYER), after.commitmentOf(PLAYER));
    }

    @Test
    void answer_neverLeavesTheAffinityRange() {
        Relationships high = Relationships.initial().withAffinity(PLAYER, Relationships.MAX - 1);
        Relationships low = Relationships.initial().withAffinity(PLAYER, Relationships.MIN + 1);

        assertEquals(Relationships.MAX,
                MeetingEffects.afterAnswer(high, PLAYER, MeetingAnswer.AGREE, NOW).affinityOf(PLAYER));
        assertEquals(Relationships.MIN,
                MeetingEffects.afterAnswer(low, PLAYER, MeetingAnswer.REFUSE, NOW).affinityOf(PLAYER));
    }

    @Test
    void answer_leavesOtherPlayersAlone() {
        UUID other = UUID.randomUUID();

        Relationships after = MeetingEffects.afterAnswer(Relationships.initial(), PLAYER, MeetingAnswer.AGREE, NOW);

        assertEquals(Relationships.DEFAULT_AFFINITY, after.affinityOf(other));
    }

    @Test
    void rudeExit_costsTheFixedAffinityAndKeepsTheStance() {
        Relationships before = Relationships.initial().withCommitment(PLAYER, new Commitment(Stance.ALLY, 1, NOW));

        Relationships after = MeetingEffects.afterRudeExit(before, PLAYER);

        assertEquals(Relationships.DEFAULT_AFFINITY - MeetingRules.RUDE_EXIT_AFFINITY_LOSS, after.affinityOf(PLAYER));
        assertEquals(new Commitment(Stance.ALLY, 1, NOW), after.commitmentOf(PLAYER));
    }

    @Test
    void rudeExit_stopsAtTheFloor() {
        Relationships before = Relationships.initial().withAffinity(PLAYER, Relationships.MIN + 2);

        assertEquals(Relationships.MIN, MeetingEffects.afterRudeExit(before, PLAYER).affinityOf(PLAYER));
    }
}
