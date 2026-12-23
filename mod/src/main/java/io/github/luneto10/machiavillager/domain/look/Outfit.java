package io.github.luneto10.machiavillager.domain.look;

import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.domain.story.Phase;

/** The bundled skin a character wears, chosen from the story state. Pure Java: no Minecraft imports. */
public enum Outfit {
    MACHIAVILLAGER_PARTNER,
    MACHIAVILLAGER_DICTATOR,
    MACHIAVILLAGER_DEPOSED,
    WORKER,
    SOLDIER,
    INFORMANT,
    GENERAL,
    OLD_GUARD;

    /** His own clothes: a partner until he rules, a dictator while he does, deposed while a player holds the Scepter. */
    public static Outfit ofMachiavillager(Phase phase, boolean deposed) {
        if (deposed) {
            return MACHIAVILLAGER_DEPOSED;
        }
        return phase == Phase.REGIME || phase == Phase.WAR ? MACHIAVILLAGER_DICTATOR : MACHIAVILLAGER_PARTNER;
    }

    /** A recruit's uniform. A rebel wears the old guard's, whatever the rank. */
    public static Outfit ofSoldier(Rank rank, boolean rebel) {
        if (rebel) {
            return OLD_GUARD;
        }
        return switch (rank) {
            case WORKER -> WORKER;
            case SOLDIER -> SOLDIER;
            // The design replaced the secret police look with the informant's: a plain villager.
            case SECRET_POLICE -> INFORMANT;
            case OFFICER -> GENERAL;
        };
    }
}
