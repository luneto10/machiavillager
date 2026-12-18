package io.github.luneto10.machiavillager.domain.witness;

/**
 * How far he sees what a player does in his village. Pure: distances are squared block distances, and the line of
 * sight is decided by the caller.
 */
public final class WitnessRules {
    /** A kill is seen only this close, and only with a clear line of sight. */
    public static final double KILL_SIGHT_BLOCKS = 24.0;
    /** Broken blocks are counted only this close; no line of sight is needed. */
    public static final double BREAK_SIGHT_BLOCKS = 32.0;
    /** The window the broken blocks are counted in, and the cooldown before the next report: five minutes. */
    public static final long BREAK_WINDOW_TICKS = 6_000L;

    static final double KILL_SIGHT_SQR = KILL_SIGHT_BLOCKS * KILL_SIGHT_BLOCKS;
    static final double BREAK_SIGHT_SQR = BREAK_SIGHT_BLOCKS * BREAK_SIGHT_BLOCKS;

    private WitnessRules() {}

    /** Whether he saw a kill: close enough, and the player was in his line of sight. */
    public static boolean seesKill(double distanceSq, boolean lineOfSight) {
        return lineOfSight && distanceSq <= KILL_SIGHT_SQR;
    }

    /** Whether he is close enough to count the blocks a player breaks. */
    public static boolean countsBreaks(double distanceSq) {
        return distanceSq <= BREAK_SIGHT_SQR;
    }
}
