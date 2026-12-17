package io.github.luneto10.machiavillager.domain.perception;

import io.github.luneto10.machiavillager.domain.Wire;
import java.util.Optional;

/** The ores a query may ask for. Pure Java: the block tags that match them live in the Minecraft layer. */
public enum OreKind {
    COAL,
    IRON,
    COPPER,
    GOLD,
    REDSTONE,
    LAPIS,
    DIAMOND,
    EMERALD;

    /** The ore named by its wire spelling, or empty for an unknown or missing name. */
    public static Optional<OreKind> parse(String wire) {
        return Wire.parse(OreKind.class, wire);
    }
}
