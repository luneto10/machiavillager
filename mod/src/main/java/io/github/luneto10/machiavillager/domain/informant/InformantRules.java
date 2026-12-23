package io.github.luneto10.machiavillager.domain.informant;

import io.github.luneto10.machiavillager.domain.story.Phase;

/** When the informant spies, from how far, and what makes him leave. Pure Java: no Minecraft imports. */
public final class InformantRules {
    /** The nearest and the farthest he stands from the player he spies on, in blocks. */
    public static final int MIN_DISTANCE = 12;
    public static final int MAX_DISTANCE = 20;

    /** A player this close makes him leave. Under the minimum distance, so he never flees on arrival. */
    public static final double FLEE_DISTANCE = 9.0;

    /** How long he listens when nobody bothers him. */
    public static final int STAY_TICKS = 90 * 20;

    /** The pause between two visits to the same player. */
    public static final long COOLDOWN_TICKS = 10 * 60 * 20L;

    /** How often the dice are rolled for each player, and how many sides they have: one side sends him. */
    public static final int ROLL_EVERY_TICKS = 30 * 20;
    public static final int ROLL_SIDES = 6;

    /**
     * The volume of the page that turns when he arrives. Minecraft carries a sound 16 blocks per unit of volume and
     * fades it with distance, so 2 reaches 32 blocks and is still clear at the farthest spot.
     */
    public static final float ARRIVAL_VOLUME = 2.0f;

    // Half of the widest view a player is assumed to have, in degrees: wider than the default, so he errs on unseen.
    private static final double VIEW_HALF_ANGLE = 75.0;
    private static final double VIEW_COSINE = Math.cos(Math.toRadians(VIEW_HALF_ANGLE));
    // Farther than this a figure is too small to be caught appearing.
    private static final double VIEW_DISTANCE = 64.0;

    private InformantRules() {}

    /** He spies only for a ruler: in the regime or the war, and not while a player holds the Scepter. */
    public static boolean spies(Phase phase, boolean throneTakenByPlayer) {
        return (phase == Phase.REGIME || phase == Phase.WAR) && !throneTakenByPlayer;
    }

    /**
     * Whether something could be on a player's screen: near enough and inside the view cone. Walls are checked by
     * the caller.
     *
     * @param cosine the cosine of the angle between where the player looks and where the thing is
     * @param distance how far it is, in blocks
     */
    public static boolean inView(double cosine, double distance) {
        return distance <= VIEW_DISTANCE && cosine >= VIEW_COSINE;
    }
}
