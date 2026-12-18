package io.github.luneto10.machiavillager.domain.army;

import io.github.luneto10.machiavillager.domain.story.Phase;

/** How big the army may grow. Pure rules: counting the soldiers in the world is the adapter's job. */
public final class ArmyRules {
    /** The most soldiers at once, kept low so the army never costs the server noticeable ticks. */
    public static final int MAX_SOLDIERS = 12;

    private ArmyRules() {}

    /** Ticks between two reinforcements in the Regime phase: a villager conscripted every three minutes. */
    public static final long REGIME_INTERVAL_TICKS = 3 * 60 * 20L;

    /** Ticks between two reinforcements in war: every minute and a half. */
    public static final long WAR_INTERVAL_TICKS = 90 * 20L;

    /** How long he waits between conscriptions in this phase, or 0 when he does not conscript at all. */
    public static long reinforcementInterval(Phase phase) {
        return switch (phase) {
            case REGIME -> REGIME_INTERVAL_TICKS;
            case WAR -> WAR_INTERVAL_TICKS;
            default -> 0;
        };
    }

    /** The rank of a conscript: always a soldier in the Regime; in war one in five is secret police or an officer. */
    public static Rank conscriptRank(Phase phase, int roll) {
        if (phase != Phase.WAR || roll >= 20) {
            return Rank.SOLDIER;
        }
        return roll < 5 ? Rank.OFFICER : Rank.SECRET_POLICE;
    }

    /** Whether one more villager may be recruited when this many soldiers already serve. */
    public static boolean canRecruit(int soldiers) {
        return soldiers < MAX_SOLDIERS;
    }
}
