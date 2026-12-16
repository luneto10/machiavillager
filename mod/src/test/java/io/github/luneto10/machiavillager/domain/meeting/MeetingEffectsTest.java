package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MeetingEffectsTest {
    private static final UUID PLAYER = UUID.randomUUID();

    @Test
    void agree_raisesAffinityAndMakesAnUndecidedPlayerAnAlly() {
        Relationships after = MeetingEffects.afterAnswer(Relationships.initial(), PLAYER, MeetingAnswer.AGREE);

        assertEquals(Relationships.DEFAULT_AFFINITY + 6, after.affinityOf(PLAYER));
        assertEquals(new Commitment(Stance.ALLY, 0), after.commitmentOf(PLAYER));
    }

    @Test
    void refuse_lowersAffinityAndMakesAnUndecidedPlayerADissident() {
        Relationships after = MeetingEffects.afterAnswer(Relationships.initial(), PLAYER, MeetingAnswer.REFUSE);

        assertEquals(Relationships.DEFAULT_AFFINITY - 8, after.affinityOf(PLAYER));
        assertEquals(new Commitment(Stance.DISSIDENT, 0), after.commitmentOf(PLAYER));
    }

    @Test
    void unsure_changesNothing() {
        Relationships before = Relationships.initial();

        Relationships after = MeetingEffects.afterAnswer(before, PLAYER, MeetingAnswer.UNSURE);

        assertEquals(Relationships.DEFAULT_AFFINITY, after.affinityOf(PLAYER));
        assertEquals(before.commitmentOf(PLAYER), after.commitmentOf(PLAYER));
    }

    @Test
    void answer_neverLeavesTheAffinityRange() {
        Relationships high = Relationships.initial().withAffinity(PLAYER, Relationships.MAX - 1);
        Relationships low = Relationships.initial().withAffinity(PLAYER, Relationships.MIN + 1);

        assertEquals(Relationships.MAX, MeetingEffects.afterAnswer(high, PLAYER, MeetingAnswer.AGREE).affinityOf(PLAYER));
        assertEquals(Relationships.MIN, MeetingEffects.afterAnswer(low, PLAYER, MeetingAnswer.REFUSE).affinityOf(PLAYER));
    }

    @Test
    void answer_leavesOtherPlayersAlone() {
        UUID other = UUID.randomUUID();

        Relationships after = MeetingEffects.afterAnswer(Relationships.initial(), PLAYER, MeetingAnswer.AGREE);

        assertEquals(Relationships.DEFAULT_AFFINITY, after.affinityOf(other));
    }

    @Test
    void rudeExit_costsTheFixedAffinityAndKeepsTheStance() {
        Relationships before = Relationships.initial().withCommitment(PLAYER, new Commitment(Stance.ALLY, 1));

        Relationships after = MeetingEffects.afterRudeExit(before, PLAYER);

        assertEquals(Relationships.DEFAULT_AFFINITY - MeetingRules.RUDE_EXIT_AFFINITY_LOSS, after.affinityOf(PLAYER));
        assertEquals(new Commitment(Stance.ALLY, 1), after.commitmentOf(PLAYER));
    }

    @Test
    void rudeExit_stopsAtTheFloor() {
        Relationships before = Relationships.initial().withAffinity(PLAYER, Relationships.MIN + 2);

        assertEquals(Relationships.MIN, MeetingEffects.afterRudeExit(before, PLAYER).affinityOf(PLAYER));
    }
}
