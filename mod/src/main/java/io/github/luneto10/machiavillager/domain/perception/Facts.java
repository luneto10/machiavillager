package io.github.luneto10.machiavillager.domain.perception;

import io.github.luneto10.machiavillager.domain.Wire;

/**
 * The wording of every fact the perception queries answer with. Pure Java: no Minecraft imports.
 */
public final class Facts {
    private static final String ELLIPSIS = "...";

    private Facts() {}

    /** The fact cut to the schema's length, ending with an ellipsis when it had to be cut. */
    public static String fit(String fact) {
        if (fact.length() <= QueryRules.FACT_MAX_LENGTH) {
            return fact;
        }
        return fact.substring(0, QueryRules.FACT_MAX_LENGTH - ELLIPSIS.length()) + ELLIPSIS;
    }

    /** "nearest village at x=-1569 z=-334, about 212 blocks NE". */
    public static String nearest(String label, LocateCache.Spot spot, int fromX, int fromZ) {
        return "nearest " + label + " at " + Compass.describe(fromX, fromZ, spot.x(), spot.z());
    }

    /** "a village he knows of at x=-1569 z=-334, about 1604 blocks W": a place from his memory, not a fresh search. */
    public static String known(String label, LocateCache.Spot spot, int fromX, int fromZ) {
        return "a " + label + " he knows of at " + Compass.describe(fromX, fromZ, spot.x(), spot.z());
    }
    /** "no village within 256 blocks": a search that found nothing is still an answer. */
    public static String noneWithin(String label) {
        return "no " + label + " within " + QueryRules.SEARCH_RADIUS_BLOCKS + " blocks";
    }

    /** "nearest diamond ore at 120 12 -34, about 9 blocks SE". */
    public static String oreFound(OreKind ore, int x, int y, int z, int fromX, int fromZ) {
        return "nearest " + Wire.name(ore) + " ore at " + x + " " + y + " " + z + ", "
                + Compass.phrase(fromX, fromZ, x, z);
    }

    /** "no diamond ore within 48 blocks, at any depth". */
    public static String noOre(OreKind ore) {
        return "no " + Wire.name(ore) + " ore within " + QueryRules.ORE_REACH_BLOCKS + " blocks, at any depth";
    }

    /** "village: not checked yet, ask again in a moment": a locate is rationed, so the answer may wait. */
    public static String notChecked(String label) {
        return label + ": not checked yet, ask again in a moment";
    }

    /** "village is not in this dimension". */
    public static String notHere(String label) {
        return label + " is not in this dimension";
    }

    /** "dragon is not a structure I can check", for a name off the allowlist. */
    public static String unknown(String arg, String what) {
        return arg + " is not " + what + " I can check";
    }

    /** "recipe: needs a name": an item that takes an arg was asked without one. */
    public static String noArg(QueryKind kind) {
        return Wire.name(kind) + ": needs a name";
    }

    /** "diamond_pickaxe is not an item". */
    public static String notAnItem(String arg) {
        return arg + " is not an item";
    }

    /** "ore: could not check": the one item failed; the others are still answered. */
    public static String couldNotCheck(QueryKind kind) {
        return Wire.name(kind) + ": could not check";
    }
}
