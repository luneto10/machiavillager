package io.github.luneto10.machiavillager.domain.faction;

import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.domain.story.Phase;

/**
 * What a faction means for a soldier of some rank. The regime state is the story phase, so no second state is kept.
 * Soldiers are never quick to hurt: they warn first, and only the harder ranks chase, and only in war.
 */
public final class FactionRules {
    /** How a soldier treats a player. */
    public enum Reaction {
        IGNORE,
        WARN,
        CHASE
    }

    /** A soldier warns a Resistance player within this many blocks. */
    public static final double WARN_RANGE = 12.0;

    /** A chasing soldier gives up when the player is farther than this, so the chase stays short. */
    public static final double CHASE_RANGE = 8.0;

    private FactionRules() {}

    /** What a soldier of this rank does about a player of this faction, this far away, in this phase. */
    public static Reaction reaction(Faction faction, Phase phase, Rank rank, double distance) {
        if (faction != Faction.RESISTANCE || phase.compareTo(Phase.REGIME) < 0 || rank == Rank.WORKER) {
            return Reaction.IGNORE;
        }
        boolean chases = phase == Phase.WAR && (rank == Rank.SECRET_POLICE || rank == Rank.OFFICER);
        if (chases && distance <= CHASE_RANGE) {
            return Reaction.CHASE;
        }
        return distance <= WARN_RANGE ? Reaction.WARN : Reaction.IGNORE;
    }
}
