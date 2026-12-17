package io.github.luneto10.machiavillager.domain.perception;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Remembers where a structure or village was found, per kind and per cell of the origin, so a repeat ask does not
 * search the world again. A "none" is remembered too, but only for a while. Bounded: the least recently used entry is
 * dropped first. Pure Java: no Minecraft imports.
 */
public final class LocateCache {

    /** A found place, horizontal only: a fact needs no height. */
    public record Spot(int x, int z) {}

    private record Key(String kind, int cellX, int cellZ) {}

    // A found place never expires; a "none" expires at its tick, so a later ask searches the world again.
    private record Stored(Optional<Spot> spot, long expiresAtTick) {}

    private final Map<Key, Stored> entries;

    /** A cache that keeps at most {@code maxEntries} answers. */
    public LocateCache(int maxEntries) {
        if (maxEntries < 1) {
            throw new IllegalArgumentException("maxEntries must be >= 1, was " + maxEntries);
        }
        this.entries = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Key, Stored> eldest) {
                return size() > maxEntries;
            }
        };
    }

    /** True when an answer, found or none, is kept for this kind near this origin and has not expired at the tick. */
    public boolean contains(String kind, int originX, int originZ, long nowTicks) {
        Stored stored = entries.get(key(kind, originX, originZ));
        return stored != null && nowTicks < stored.expiresAtTick();
    }

    /** The place kept for this kind near this origin, or empty when it was searched and none was there. */
    public Optional<Spot> get(String kind, int originX, int originZ) {
        Stored stored = entries.get(key(kind, originX, originZ));
        return stored == null ? Optional.empty() : stored.spot();
    }

    /** Keeps the answer found at the tick: a place forever, a "none" for {@link QueryRules#NONE_TTL_TICKS}. */
    public void put(String kind, int originX, int originZ, Optional<Spot> spot, long nowTicks) {
        long expiresAt = spot.isPresent() ? Long.MAX_VALUE : nowTicks + QueryRules.NONE_TTL_TICKS;
        entries.put(key(kind, originX, originZ), new Stored(spot, expiresAt));
    }

    /** How many answers are kept now. */
    public int size() {
        return entries.size();
    }

    private static Key key(String kind, int originX, int originZ) {
        return new Key(kind, originX >> QueryRules.CELL_SHIFT, originZ >> QueryRules.CELL_SHIFT);
    }
}
