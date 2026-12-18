package io.github.luneto10.machiavillager.domain.faction;

import io.github.luneto10.machiavillager.domain.story.Phase;

/** What a faction means for the soldiers. The regime state is the story phase, so no second state is kept. */
public final class FactionRules {
    private FactionRules() {}

    /** Whether soldiers attack a player of this faction on sight: only the Resistance, and only in war. */
    public static boolean soldiersAttack(Faction faction, Phase phase) {
        return faction == Faction.RESISTANCE && phase == Phase.WAR;
    }

    /** Whether the regime is tense: from the Regime phase on, the Resistance is watched. */
    public static boolean watched(Faction faction, Phase phase) {
        return faction == Faction.RESISTANCE && phase.compareTo(Phase.REGIME) >= 0;
    }
}
