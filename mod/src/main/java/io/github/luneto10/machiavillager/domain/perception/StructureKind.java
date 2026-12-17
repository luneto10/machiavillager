package io.github.luneto10.machiavillager.domain.perception;

import io.github.luneto10.machiavillager.domain.Wire;
import java.util.Optional;

/**
 * The structures a query may ask for. Each one is found by its tag or, for fortress and bastion, by its structure
 * key, in the one dimension it generates in. Pure Java: the tags and keys live in the Minecraft layer.
 */
public enum StructureKind {
    MONUMENT,
    MANSION,
    FORTRESS,
    BASTION;

    /** The structure named by its wire spelling, or empty for an unknown or missing name. */
    public static Optional<StructureKind> parse(String wire) {
        return Wire.parse(StructureKind.class, wire);
    }
}
