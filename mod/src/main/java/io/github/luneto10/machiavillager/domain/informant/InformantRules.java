package io.github.luneto10.machiavillager.domain.informant;

import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.story.Phase;

/** When the informant spies, from how far, and what makes him leave. Pure Java: no Minecraft imports. */
public final class InformantRules {
    /** The nearest and the farthest he stands from the player he spies on, in blocks. */
    public static final int MIN_DISTANCE = 12;
    public static final int MAX_DISTANCE = 20;

    /** A player this close has caught him. Under the minimum distance, so he is never caught on arrival. */
    public static final double CATCH_DISTANCE = 9.0;

    /** How long he runs once caught, before he simply vanishes. */
    public static final int RUN_TICKS = 3 * 20;

    /** The shortest and longest wait between two of his small noises while he listens. */
    public static final int MIN_NOISE_TICKS = 8 * 20;
    public static final int MAX_NOISE_TICKS = 20 * 20;

    /** How long he listens when nobody bothers him. */
    public static final int STAY_TICKS = 90 * 20;

    /** The pause between two visits to the same player. */
    public static final long COOLDOWN_TICKS = 10 * 60 * 20L;

    /** How often the dice are rolled for each player, and how many sides they have: one side sends him. */
    public static final int ROLL_EVERY_TICKS = 30 * 20;
    public static final int ROLL_SIDES = 6;
    /** A player in the Resistance is watched twice as often; one who stands with him, a third as often. */
    public static final int RESISTANCE_ROLL_SIDES = 3;
    public static final int LOYAL_ROLL_SIDES = 18;

    /**
     * His sounds are played this far from the player, toward him, so their loudness is ours to set: a sound played
     * where he stands would fade out at 16 blocks and could only reach a far player by being loud.
     */
    public static final double SOUND_DISTANCE = 4.0;

    /** How much of the recording the player hears with him as close as he gets, and as far as he stands. */
    public static final double NEAR_LOUDNESS = 0.16;
    public static final double FAR_LOUDNESS = 0.035;

    /** The hum's recording is stronger than the page's, so it is played this much fainter. */
    private static final double HUM_SHARE = 0.6;

    /** The shortest time between two hums: most of his noises are the page, so the hum stays rare. */
    public static final int HUM_COOLDOWN_TICKS = 40 * 20;

    // Half of the widest view a player is assumed to have, in degrees: wider than the default, so he errs on unseen.
    private static final double VIEW_HALF_ANGLE = 75.0;
    private static final double VIEW_COSINE = Math.cos(Math.toRadians(VIEW_HALF_ANGLE));
    // Farther than this a figure is too small to be caught appearing.
    private static final double VIEW_DISTANCE = 64.0;

    private InformantRules() {}

    /** The sides of the die for a player who stands on this side: one side sends him. */
    public static int rollSides(Faction standing) {
        return switch (standing) {
            case RESISTANCE -> RESISTANCE_ROLL_SIDES;
            case NEUTRAL -> ROLL_SIDES;
            case LOYAL -> LOYAL_ROLL_SIDES;
        };
    }

    /** The volume of the turning page for a player this far from him: very soft, rising as they come closer. */
    public static float pageVolume(double distance) {
        double away = Math.clamp((distance - CATCH_DISTANCE) / (MAX_DISTANCE - CATCH_DISTANCE), 0.0, 1.0);
        // Equal steps in distance are equal steps to the ear, so the ratio is interpolated, not the difference.
        double loudness = NEAR_LOUDNESS * Math.pow(FAR_LOUDNESS / NEAR_LOUDNESS, away);
        // The game fades a sound in a straight line to nothing at 16 blocks; ask for that much more.
        return (float) (loudness / (1 - SOUND_DISTANCE / 16));
    }

    /** The volume of his hum for a player this far from him. */
    public static float humVolume(double distance) {
        return (float) (pageVolume(distance) * HUM_SHARE);
    }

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
