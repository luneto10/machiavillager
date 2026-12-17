package io.github.luneto10.machiavillager.domain.perception;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.time.Cooldown;
import org.junit.jupiter.api.Test;

class QueryRulesTest {

    @Test
    void rateLimit_allowsAQueryOnlyEveryTwentyTicks() {
        Cooldown queries = new Cooldown(QueryRules.RATE_LIMIT_TICKS);
        queries.tryUse(100);

        assertFalse(queries.tryUse(119));
        assertTrue(queries.tryUse(120));
    }

    @Test
    void locateWindow_allowsAFreshLocateOnlyEveryTwoHundredTicks() {
        Cooldown locates = new Cooldown(QueryRules.LOCATE_COOLDOWN_TICKS);
        locates.tryUse(0);

        assertFalse(locates.tryUse(199));
        assertTrue(locates.tryUse(200));
    }

    @Test
    void cellSize_isFiveHundredTwelveBlocks() {
        assertTrue(1 << QueryRules.CELL_SHIFT == 512);
    }
}
