package io.github.luneto10.machiavillager.domain.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class HitReactionTest {
    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final long START = 0L;
    private static final long ONE_TICK = 1L;
    private static final int HITS_IN_A_FLURRY = 10;

    @Test
    void firstHit_lowersAffinity_andRaisesIndependence() {
        Relationships before = Relationships.initial();

        Relationships after = new HitReaction().apply(before, ALICE, START);

        assertEquals(Relationships.DEFAULT_AFFINITY - HitReaction.AFFINITY_LOSS, after.affinityOf(ALICE));
        assertEquals(HitReaction.INDEPENDENCE_GAIN, after.independence());
        assertEquals(Relationships.DEFAULT_AFFINITY, before.affinityOf(ALICE));
        assertEquals(0, before.independence());
    }

    @Test
    void lightTap_costsTwoAffinity_notTen() {
        Relationships after = new HitReaction().apply(Relationships.initial(), ALICE, START);

        // Pinned to the number: a punch is a small offense, not a death threat.
        assertEquals(48, after.affinityOf(ALICE));
    }

    @Test
    void spamHits_countOncePerCooldown() {
        HitReaction reaction = new HitReaction();
        Relationships relations = Relationships.initial();

        for (int i = 0; i < HITS_IN_A_FLURRY; i++) {
            relations = reaction.apply(relations, ALICE, START + i);
        }

        assertEquals(Relationships.DEFAULT_AFFINITY - HitReaction.AFFINITY_LOSS, relations.affinityOf(ALICE));
        assertEquals(HitReaction.INDEPENDENCE_GAIN, relations.independence());
    }

    @Test
    void afterAffinityCooldown_affinityDropsAgain_butIndependenceStillCooling() {
        HitReaction reaction = new HitReaction();
        Relationships relations = reaction.apply(Relationships.initial(), ALICE, START);

        relations = reaction.apply(relations, ALICE, START + HitReaction.AFFINITY_COOLDOWN_TICKS);

        assertEquals(Relationships.DEFAULT_AFFINITY - 2 * HitReaction.AFFINITY_LOSS, relations.affinityOf(ALICE));
        assertEquals(HitReaction.INDEPENDENCE_GAIN, relations.independence());
    }

    @Test
    void twoPlayers_shareIndependenceCooldown() {
        HitReaction reaction = new HitReaction();
        Relationships relations = reaction.apply(Relationships.initial(), ALICE, START);

        relations = reaction.apply(relations, BOB, START + ONE_TICK);

        assertEquals(Relationships.DEFAULT_AFFINITY - HitReaction.AFFINITY_LOSS, relations.affinityOf(BOB));
        assertEquals(HitReaction.INDEPENDENCE_GAIN, relations.independence());
    }

    @Test
    void otherPlayersAffinityUnchanged() {
        HitReaction reaction = new HitReaction();

        Relationships relations = reaction.apply(Relationships.initial(), ALICE, START);

        assertEquals(Relationships.DEFAULT_AFFINITY, relations.affinityOf(BOB));
    }

    @Test
    void firstHit_mayReact() {
        assertTrue(new HitReaction().mayReact(ALICE, START));
    }

    @Test
    void secondHitWithinSpeechCooldown_mayNotReact() {
        HitReaction reaction = new HitReaction();
        reaction.mayReact(ALICE, START);

        assertFalse(reaction.mayReact(ALICE, START + HitReaction.SPEECH_COOLDOWN_TICKS - ONE_TICK));
    }

    @Test
    void afterSpeechCooldown_mayReactAgain() {
        HitReaction reaction = new HitReaction();
        reaction.mayReact(ALICE, START);

        assertTrue(reaction.mayReact(ALICE, START + HitReaction.SPEECH_COOLDOWN_TICKS));
    }

    @Test
    void speechCooldown_isIndependentPerAttacker() {
        HitReaction reaction = new HitReaction();
        reaction.mayReact(ALICE, START);

        assertTrue(reaction.mayReact(BOB, START + ONE_TICK));
    }

    @Test
    void mayReact_doesNotChangeApplyAffinityCooldown() {
        HitReaction reaction = new HitReaction();
        reaction.mayReact(ALICE, START);

        Relationships relations = reaction.apply(Relationships.initial(), ALICE, START);
        Relationships again = reaction.apply(relations, ALICE, START + ONE_TICK);

        assertEquals(Relationships.DEFAULT_AFFINITY - HitReaction.AFFINITY_LOSS, relations.affinityOf(ALICE));
        assertEquals(relations.affinityOf(ALICE), again.affinityOf(ALICE));
    }
}
