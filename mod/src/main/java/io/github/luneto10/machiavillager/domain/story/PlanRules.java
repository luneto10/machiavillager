package io.github.luneto10.machiavillager.domain.story;

import java.util.Optional;
import java.util.Random;

/** The rules of his plan. Pure: every change returns a new Plan, and the caller saves it. */
public final class PlanRules {

    private PlanRules() {}

    /** The scheme a world rolls from its seed: the same seed always gives the same scheme. */
    public static Scheme roll(long seed) {
        Scheme[] schemes = Scheme.values();
        return schemes[new Random(seed).nextInt(schemes.length)];
    }

    /** A new plan: the rolled scheme, no target yet, not locked. */
    public static Plan fresh(long seed) {
        return new Plan(roll(seed), Optional.empty(), false);
    }

    /** Whether the plan already points at a village. */
    public static boolean hasTarget(Plan plan) {
        return plan.target().isPresent();
    }

    /** Aims the plan at a village, but only when it has no target yet: the first village stays the target. */
    public static Plan withTarget(Plan plan, int x, int z) {
        return hasTarget(plan) ? plan : forceTarget(plan, x, z);
    }

    /** Aims the plan at a village even when it has one. Dev only: a real target never changes. */
    public static Plan forceTarget(Plan plan, int x, int z) {
        return new Plan(plan.scheme(), Optional.of(new Plan.Target(x, z)), plan.locked());
    }

    /** Locks the scheme. Locking a locked plan changes nothing. */
    public static Plan lock(Plan plan) {
        return new Plan(plan.scheme(), plan.target(), true);
    }

    /** Changes the scheme, but only while it is not locked: a locked plan comes back unchanged. */
    public static Plan withScheme(Plan plan, Scheme scheme) {
        return plan.locked() ? plan : forceScheme(plan, scheme);
    }

    /** Changes the scheme even when it is locked. Dev only: the lock is a story rule, not a data rule. */
    public static Plan forceScheme(Plan plan, Scheme scheme) {
        return new Plan(scheme, plan.target(), plan.locked());
    }
}
