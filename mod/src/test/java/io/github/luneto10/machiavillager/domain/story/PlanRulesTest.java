package io.github.luneto10.machiavillager.domain.story;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.Wire;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PlanRulesTest {
    private static final int SEED_COUNT = 3000;
    // A third of the seeds each: the bounds allow for chance, and fail only a scheme that never comes up.
    private static final int MIN_PER_SCHEME = 800;
    private static final int MAX_PER_SCHEME = 1200;

    @Test
    void roll_isTheSameForTheSameSeed() {
        assertEquals(PlanRules.roll(42L), PlanRules.roll(42L));
    }

    @Test
    void roll_reachesEverySchemeAndSpreadsThemEvenly() {
        int[] counts = new int[Scheme.values().length];
        for (long seed = 0; seed < SEED_COUNT; seed++) {
            counts[PlanRules.roll(seed).ordinal()]++;
        }

        for (Scheme scheme : Scheme.values()) {
            int count = counts[scheme.ordinal()];
            assertTrue(count >= MIN_PER_SCHEME && count <= MAX_PER_SCHEME,
                    () -> scheme + " rolled " + count + " times");
        }
    }

    @Test
    void fresh_hasTheRolledSchemeNoTargetAndIsNotLocked() {
        Plan plan = PlanRules.fresh(7L);

        assertEquals(PlanRules.roll(7L), plan.scheme());
        assertFalse(PlanRules.hasTarget(plan));
        assertFalse(plan.locked());
    }

    @Test
    void withTarget_setsTheTargetWhenThereIsNone() {
        Plan plan = PlanRules.withTarget(PlanRules.fresh(7L), 120, -340);

        assertEquals(Optional.of(new Plan.Target(120, -340)), plan.target());
    }

    @Test
    void withTarget_neverChangesAnExistingTarget() {
        Plan aimed = PlanRules.withTarget(PlanRules.fresh(7L), 120, -340);

        assertEquals(aimed, PlanRules.withTarget(aimed, 5, 5));
    }

    @Test
    void forceTarget_replacesAnExistingTarget() {
        Plan aimed = PlanRules.withTarget(PlanRules.fresh(7L), 120, -340);

        assertEquals(Optional.of(new Plan.Target(5, 5)), PlanRules.forceTarget(aimed, 5, 5).target());
    }

    @Test
    void lock_keepsSchemeAndTargetAndLocks() {
        Plan aimed = PlanRules.withTarget(PlanRules.fresh(7L), 120, -340);

        Plan locked = PlanRules.lock(aimed);

        assertTrue(locked.locked());
        assertEquals(aimed.scheme(), locked.scheme());
        assertEquals(aimed.target(), locked.target());
    }

    @Test
    void withScheme_changesTheSchemeBeforeTheLock() {
        Plan plan = PlanRules.fresh(7L);
        Scheme other = otherThan(plan.scheme());

        assertEquals(other, PlanRules.withScheme(plan, other).scheme());
    }

    @Test
    void withScheme_isRefusedAfterTheLock() {
        Plan locked = PlanRules.lock(PlanRules.fresh(7L));

        assertEquals(locked, PlanRules.withScheme(locked, otherThan(locked.scheme())));
    }

    @Test
    void forceScheme_worksEvenAfterTheLock() {
        Plan locked = PlanRules.lock(PlanRules.fresh(7L));
        Scheme other = otherThan(locked.scheme());

        Plan forced = PlanRules.forceScheme(locked, other);

        assertEquals(other, forced.scheme());
        assertTrue(forced.locked());
    }

    @Test
    void schemeWireNames_matchTheContractAndRoundTrip() {
        assertEquals("legion", Wire.name(Scheme.LEGION));
        assertEquals("emerald_bank", Wire.name(Scheme.EMERALD_BANK));
        assertEquals("the_order", Wire.name(Scheme.THE_ORDER));
        for (Scheme scheme : Scheme.values()) {
            assertEquals(Optional.of(scheme), Wire.parse(Scheme.class, Wire.name(scheme)));
        }
        assertEquals(Optional.empty(), Wire.parse(Scheme.class, "nope"));
    }

    private static Scheme otherThan(Scheme scheme) {
        return Scheme.values()[(scheme.ordinal() + 1) % Scheme.values().length];
    }
}
