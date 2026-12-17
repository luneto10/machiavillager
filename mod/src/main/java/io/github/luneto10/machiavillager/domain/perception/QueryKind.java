package io.github.luneto10.machiavillager.domain.perception;

/**
 * What a query item asks about. The wire spelling is the constant name in lowercase, as for every enum on the
 * bridge. Pure Java: no Minecraft imports.
 */
public enum QueryKind {
    VILLAGE,
    STRUCTURE,
    ORE,
    RECIPE,
    NEARBY;

    /** Whether the item needs a name in its arg; village and nearby look at what is around him and take none. */
    public boolean needsArg() {
        return this == STRUCTURE || this == ORE || this == RECIPE;
    }
}
