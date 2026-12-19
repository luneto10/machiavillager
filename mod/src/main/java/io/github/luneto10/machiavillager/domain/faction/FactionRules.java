package io.github.luneto10.machiavillager.domain.faction;

import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import java.util.Optional;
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

    /** A chase lasts at most this long, in ticks (ten seconds), however close the player stays. */
    public static final int MAX_CHASE_TICKS = 200;

    /** After a chase the soldier rests this long before it may chase again (thirty seconds). */
    public static final int REST_TICKS = 600;

    /** A soldier drops its target when the player is farther than this, so a player who runs away is left alone. */
    public static final double GIVE_UP_RANGE = 10.0;

    /** A soldier must have noticed a player this long, five seconds, before it may chase: the warning is a real chance. */
    public static final int GRACE_TICKS = 100;

    /** At most this many soldiers chase one player at once, so a patrol never piles on. */
    public static final int MAX_CHASERS = 2;

    private FactionRules() {}

    /** Whether a soldier that noticed a player this long ago, with this many others already on them, may chase. */
    public static boolean mayChase(int noticedTicks, int otherChasers) {
        return noticedTicks >= GRACE_TICKS && otherChasers < MAX_CHASERS;
    }

    /** Whether a soldier that has chased this long, at this distance, stops. The limit on its aggression. */
    public static boolean givesUp(int chasingTicks, double distance) {
        return chasingTicks >= MAX_CHASE_TICKS || distance > GIVE_UP_RANGE;
    }

    /**
     * The side a player is on for the soldiers. A side taken by an act (a coup, a command) counts first; a neutral
     * player is judged by their stance on his plan, so an ally is never treated as an enemy and a dissident is. A
     * Loyal player who answered against his plan is a traitor: their deeds say loyal, their word says otherwise, and
     * the soldiers treat them as the enemy they are.
     */
    public static Faction standing(Faction taken, Stance stance) {
        if (isTraitor(taken, stance)) {
            return Faction.RESISTANCE;
        }
        if (taken != Faction.NEUTRAL) {
            return taken;
        }
        return switch (stance) {
            case ALLY -> Faction.LOYAL;
            case DISSIDENT -> Faction.RESISTANCE;
            case UNDECIDED -> Faction.NEUTRAL;
        };
    }

    /** Whether a player serves the empire by their deeds but answered against his plan. */
    public static boolean isTraitor(Faction taken, Stance stance) {
        return taken == Faction.LOYAL && stance == Stance.DISSIDENT;
    }

    /**
     * The stance a side implies, so a player is never Resistance and an ally at once: Loyal backs his plan, Resistance
     * opposes it, and Neutral implies nothing (their own answers stand).
     */
    public static Optional<Stance> stanceFor(Faction side) {
        return switch (side) {
            case LOYAL -> Optional.of(Stance.ALLY);
            case RESISTANCE -> Optional.of(Stance.DISSIDENT);
            case NEUTRAL -> Optional.empty();
        };
    }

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
