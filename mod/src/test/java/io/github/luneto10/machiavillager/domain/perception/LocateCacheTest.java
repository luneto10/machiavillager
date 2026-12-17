package io.github.luneto10.machiavillager.domain.perception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class LocateCacheTest {
    private static final LocateCache.Spot VILLAGE = new LocateCache.Spot(-1569, -334);
    private static final long AT_TICK = 100;

    @Test
    void get_returnsTheKeptPlaceForTheSameCell() {
        LocateCache cache = new LocateCache(8);
        cache.put("village", 10, 10, Optional.of(VILLAGE), AT_TICK);

        assertEquals(Optional.of(VILLAGE), cache.get("village", 10, 10));
    }

    @Test
    void contains_hitsAnyOriginInTheSameFiveHundredTwelveBlockCell() {
        LocateCache cache = new LocateCache(8);
        cache.put("village", 10, 10, Optional.of(VILLAGE), AT_TICK);

        assertTrue(cache.contains("village", 500, 500, AT_TICK));
    }

    @Test
    void contains_missesAnOriginInTheNextCell() {
        LocateCache cache = new LocateCache(8);
        cache.put("village", 10, 10, Optional.of(VILLAGE), AT_TICK);

        assertFalse(cache.contains("village", 512, 10, AT_TICK));
    }

    @Test
    void contains_keepsEachKindApart() {
        LocateCache cache = new LocateCache(8);
        cache.put("village", 10, 10, Optional.of(VILLAGE), AT_TICK);

        assertFalse(cache.contains("monument", 10, 10, AT_TICK));
    }

    @Test
    void foundPlace_neverExpires() {
        LocateCache cache = new LocateCache(8);
        cache.put("village", 10, 10, Optional.of(VILLAGE), AT_TICK);

        assertTrue(cache.contains("village", 10, 10, Long.MAX_VALUE - 1));
    }

    @Test
    void noneIsRememberedUntilItsTtlPasses() {
        LocateCache cache = new LocateCache(8);
        cache.put("mansion", 0, 0, Optional.empty(), AT_TICK);
        long lastTickInTtl = AT_TICK + QueryRules.NONE_TTL_TICKS - 1;

        assertTrue(cache.contains("mansion", 0, 0, lastTickInTtl));
        assertEquals(Optional.empty(), cache.get("mansion", 0, 0));
    }

    @Test
    void noneExpiresExactlyAtTheTtlTick() {
        LocateCache cache = new LocateCache(8);
        cache.put("mansion", 0, 0, Optional.empty(), AT_TICK);

        assertFalse(cache.contains("mansion", 0, 0, AT_TICK + QueryRules.NONE_TTL_TICKS));
    }

    @Test
    void put_dropsTheLeastRecentlyUsedEntryWhenFull() {
        LocateCache cache = new LocateCache(2);
        cache.put("village", 0, 0, Optional.of(VILLAGE), AT_TICK);
        cache.put("monument", 0, 0, Optional.empty(), AT_TICK);
        cache.put("mansion", 0, 0, Optional.empty(), AT_TICK);

        assertEquals(2, cache.size());
        assertFalse(cache.contains("village", 0, 0, AT_TICK));
        assertTrue(cache.contains("mansion", 0, 0, AT_TICK));
    }

    @Test
    void constructor_refusesAnEmptyBound() {
        assertThrows(IllegalArgumentException.class, () -> new LocateCache(0));
    }
}
