package io.github.luneto10.machiavillager.domain.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RelationshipsCommitmentTest {
    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Test
    void oldSave_withoutCommitments_loadsAsUndecidedWithNoStoredStance() {
        // A save from before the stance: only affinities and independence exist.
        Relationships old = Relationships.restored(Map.of(ALICE, 62), 40);

        assertEquals(Commitment.initial(), old.commitmentOf(ALICE));
        assertTrue(old.storedStance(ALICE).isEmpty());
        assertEquals(62, old.affinityOf(ALICE));
    }

    @Test
    void commitment_survivesRestoreAndKeepsAffinity() {
        Relationships saved = Relationships.initial()
                .withAffinity(ALICE, 71)
                .withCommitment(ALICE, new Commitment(Stance.DISSIDENT, 1, 500L));

        Relationships loaded = Relationships.restored(saved.affinities(), saved.commitments(), saved.independence());

        assertEquals(new Commitment(Stance.DISSIDENT, 1, 500L), loaded.commitmentOf(ALICE));
        assertEquals(Stance.DISSIDENT, loaded.storedStance(ALICE).orElseThrow());
        assertEquals(71, loaded.affinityOf(ALICE));
    }

    @Test
    void settingAffinity_keepsTheCommitment() {
        Relationships changed = Relationships.initial()
                .withCommitment(ALICE, new Commitment(Stance.ALLY, 0, 500L))
                .withAffinity(ALICE, 80);

        assertEquals(Stance.ALLY, changed.commitmentOf(ALICE).stance());
    }
}
