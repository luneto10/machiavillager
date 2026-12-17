package io.github.luneto10.machiavillager.domain.perception;

/**
 * The numbers the perception queries live by. Each one bounds a cost on the server thread, so they are named here
 * rather than repeated in the scanners. Pure Java: no Minecraft imports.
 */
public final class QueryRules {

    /** Ticks between two query actions: the scans never run more often than this. */
    public static final long RATE_LIMIT_TICKS = 20;
    /** Ticks between two fresh locates, shared by every structure kind: a locate is the costly call. */
    public static final long LOCATE_COOLDOWN_TICKS = 200;
    /** Ticks a "none" answer is kept before the world is searched again. A found place never expires. */
    public static final long NONE_TTL_TICKS = 6000;
    /** Most located answers kept; the least recently used is dropped first. */
    public static final int CACHE_MAX_ENTRIES = 64;
    /** A locate is cached per cell of 2^9 = 512 blocks: a structure does not move, so a nearby origin reuses it. */
    public static final int CELL_SHIFT = 9;
    /** The search radius of a fresh locate, in chunks; the world search is kept short on purpose. */
    public static final int SEARCH_RADIUS_CHUNKS = 16;
    /** The same radius in blocks, as the facts say it. */
    public static final int SEARCH_RADIUS_BLOCKS = 256;
    /** Ore search reach, horizontal and vertical, from him. */
    public static final int ORE_REACH_BLOCKS = 48;
    public static final int ORE_REACH_Y_BLOCKS = 32;
    /** Blocks one ore query may read before it answers with what it has found so far. */
    public static final long ORE_BLOCK_BUDGET = 120_000;
    /** Living things within this many blocks of him are listed. */
    public static final int NEARBY_RANGE_BLOCKS = 24;
    /** Entities listed at most in the nearby fact, after filtering and sorting. */
    public static final int NEARBY_LIMIT = 64;
    /** Players, and groups of mobs, listed on one fact line. */
    public static final int LINE_ITEMS_MAX = 5;
    /** The facts one answer may carry; the schema allows at most this many. */
    public static final int MAX_FACTS = 8;
    /** Longest fact the schema allows. */
    public static final int FACT_MAX_LENGTH = 160;

    private QueryRules() {}
}
