package io.github.luneto10.machiavillager.domain.look;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.lines.AffinityBand;

/** The expression he shows to one player. Pure Java: no Minecraft imports. */
public enum Face {
    NORMAL,
    ANGRY,
    MOCKING,
    SUSPICIOUS;

    /**
     * His face for one player: an offence that just happened wins, then a low affinity, then his mood.
     * A player he likes is never glared at for a bad mood, only mocked.
     */
    public static Face of(int affinity, Mood mood, boolean justOffended) {
        AffinityBand band = AffinityBand.of(affinity);
        if (justOffended || band == AffinityBand.DESPISED) {
            return ANGRY;
        }
        if (band == AffinityBand.DISTRUSTED) {
            return SUSPICIOUS;
        }
        return switch (mood) {
            case CALM -> NORMAL;
            case BORED -> MOCKING;
            case IRRITATED -> band == AffinityBand.NEUTRAL ? ANGRY : MOCKING;
        };
    }
}
