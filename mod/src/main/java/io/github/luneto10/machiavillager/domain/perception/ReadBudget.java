package io.github.luneto10.machiavillager.domain.perception;

/**
 * A hard cap on how many blocks one query may read. Charging is all or nothing: a read that would pass the cap is
 * refused, so the scan stops with the answer it already has. Mutable on purpose: one budget per query. Pure Java.
 */
public final class ReadBudget {
    private final long limit;
    private long spent;

    /** A budget of {@code limit} blocks. */
    public ReadBudget(long limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("limit must be >= 0, was " + limit);
        }
        this.limit = limit;
    }

    /** Takes {@code blocks} from the budget when they fit; false, and nothing taken, when they do not. */
    public boolean tryCharge(long blocks) {
        if (spent + blocks > limit) {
            return false;
        }
        spent += blocks;
        return true;
    }

    /** True when {@code blocks} more would still fit. Takes nothing. */
    public boolean canRead(long blocks) {
        return spent + blocks <= limit;
    }

    /** Blocks taken so far. */
    public long spent() {
        return spent;
    }
}
