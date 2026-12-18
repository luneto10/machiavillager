package io.github.luneto10.machiavillager.domain.witness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.bridge.GameEvent;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WitnessTest {

    @Test
    void aKillIsSeenWithinTwentyFourBlocksAndALineOfSight() {
        assertTrue(WitnessRules.seesKill(24.0 * 24.0, true));
        assertFalse(WitnessRules.seesKill(24.0 * 24.0 + 1, true));
        assertFalse(WitnessRules.seesKill(4.0, false));
    }

    @Test
    void blocksAreCountedWithinThirtyTwoBlocksWithNoLineOfSightNeeded() {
        assertTrue(WitnessRules.countsBreaks(32.0 * 32.0));
        assertFalse(WitnessRules.countsBreaks(32.0 * 32.0 + 1));
    }

    @Test
    void theFirstBreakOpensAWindowAndCountsOne() {
        BreakTally.Step step = BreakTally.NONE.breakAt(100L);

        assertEquals(new BreakTally(100L, 1), step.tally());
        assertEquals(0, step.closedCount());
    }

    @Test
    void breaksInsideTheWindowAddUpWithoutReporting() {
        BreakTally tally = BreakTally.NONE.breakAt(100L).tally();

        BreakTally.Step step = tally.breakAt(100L + WitnessRules.BREAK_WINDOW_TICKS - 1);

        assertEquals(new BreakTally(100L, 2), step.tally());
        assertEquals(0, step.closedCount());
    }

    @Test
    void theFirstBreakAfterTheWindowReportsTheClosedCountOnce() {
        BreakTally tally = new BreakTally(100L, 20);

        BreakTally.Step step = tally.breakAt(100L + WitnessRules.BREAK_WINDOW_TICKS);

        assertEquals(20, step.closedCount());
        assertEquals(new BreakTally(100L + WitnessRules.BREAK_WINDOW_TICKS, 1), step.tally());
    }

    @Test
    void theWindowIsFiveMinutesOfTicks() {
        assertEquals(6_000L, WitnessRules.BREAK_WINDOW_TICKS);
    }

    @Test
    void aWitnessedKindNeedsItsCountAndAnyOtherKindMustNotCarryOne() {
        UUID player = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
        Instant now = Instant.parse("2026-10-18T12:00:00Z");

        assertEquals(24, new GameEvent("evt_1", now, player, "Luciano", GameEventKind.BLOCKS_BROKEN, null, 24).count());
        assertThrows(() -> new GameEvent("evt_1", now, player, "Luciano", GameEventKind.BLOCKS_BROKEN));
        assertThrows(() -> new GameEvent("evt_1", now, player, "Luciano", GameEventKind.HIT, null, 1));
    }

    private static void assertThrows(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("expected IllegalArgumentException");
    }
}
