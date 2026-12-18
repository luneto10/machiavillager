package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.debt.DebtOwed;

import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.Objects;

/**
 * What he knows when a summoned meeting starts. Immutable.
 *
 * @param phase the story phase; the status topic depends on it
 * @param knowsVillage whether he has found a village to talk about
 * @param affinity how much he likes the player
 * @param independence how much he needs nobody
 * @param stance where the player stands on his plan
 * @param planReady whether his plan exists and points at a village, so the question can be asked
 * @param gossipAbout the player he talks badly about, or null when no one fits
 * @param debt what the player still owes him, or null when they owe nothing
 */
public record Briefing(
        Phase phase,
        boolean knowsVillage,
        int affinity,
        int independence,
        Stance stance,
        boolean planReady,
        String gossipAbout,
        DebtOwed debt) {
    public Briefing {
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(stance, "stance");
    }

    /** A briefing for a player who owes him nothing. */
    public Briefing(
            Phase phase,
            boolean knowsVillage,
            int affinity,
            int independence,
            Stance stance,
            boolean planReady,
            String gossipAbout) {
        this(phase, knowsVillage, affinity, independence, stance, planReady, gossipAbout, null);
    }
}
