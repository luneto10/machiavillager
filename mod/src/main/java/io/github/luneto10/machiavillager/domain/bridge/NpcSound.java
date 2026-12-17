package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.Wire;
import java.util.Optional;

/**
 * The sounds the backend may ask him to play. The wire name is the constant name in lowercase. Pure Java: no
 * Minecraft imports; the vanilla sound for each one lives in the minecraft layer.
 */
public enum NpcSound {
    VILLAGER_YES,
    VILLAGER_NO,
    VILLAGER_CELEBRATE,
    BELL,
    THUNDER;

    /** One sound at a time for the whole server: ten seconds between any two, so he cannot be spammed. */
    public static final int COOLDOWN_TICKS = 200;

    /** The spelling the backend sees. */
    public String wire() {
        return Wire.name(this);
    }

    /** The sound whose wire name matches exactly, or empty for an unknown or missing name. */
    public static Optional<NpcSound> fromWire(String wire) {
        return Wire.parse(NpcSound.class, wire);
    }
}
