package io.github.luneto10.machiavillager.domain.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalLong;
import org.junit.jupiter.api.Test;

class GiftRuleTest {
    private static final long GIFT_TICK = 1_000;

    @Test
    void firstGift_isAccepted_andAddsTen() {
        GiftRule.GiftOutcome outcome = GiftRule.give(50, OptionalLong.empty(), 0);

        assertTrue(outcome.accepted());
        assertEquals(60, outcome.affinity());
    }

    @Test
    void gift_clampsAffinityAtOneHundred() {
        assertEquals(100, GiftRule.give(95, OptionalLong.empty(), 0).affinity());
        assertEquals(100, GiftRule.give(100, OptionalLong.empty(), 0).affinity());
    }

    @Test
    void gift_insideTheHour_isRefused_andChangesNothing() {
        long justBeforeHourEnds = GIFT_TICK + GiftRule.COOLDOWN_TICKS - 1;

        GiftRule.GiftOutcome outcome = GiftRule.give(50, OptionalLong.of(GIFT_TICK), justBeforeHourEnds);

        assertFalse(outcome.accepted());
        assertEquals(50, outcome.affinity());
    }

    @Test
    void gift_exactlyAfterTheHour_isAccepted() {
        long hourLater = GIFT_TICK + GiftRule.COOLDOWN_TICKS;

        GiftRule.GiftOutcome outcome = GiftRule.give(50, OptionalLong.of(GIFT_TICK), hourLater);

        assertTrue(outcome.accepted());
        assertEquals(60, outcome.affinity());
    }

    @Test
    void gift_atLowAffinity_stillAddsTen() {
        assertEquals(10, GiftRule.give(0, OptionalLong.empty(), 0).affinity());
        assertEquals(15, GiftRule.give(5, OptionalLong.empty(), 0).affinity());
    }
}
