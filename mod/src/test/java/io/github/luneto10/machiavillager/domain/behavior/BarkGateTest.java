package io.github.luneto10.machiavillager.domain.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.lines.LineKind;
import org.junit.jupiter.api.Test;

class BarkGateTest {
    private static final long HIT_TICK = 1_000L;
    private static final long WINDOW_END = HIT_TICK + BarkGate.QUIET_TICKS;

    @Test
    void offer_speaksAtOnce_whenNoQuietWindowIsOpen() {
        BarkGate<String> gate = new BarkGate<>();

        assertEquals(BarkGate.Outcome.SPEAK_NOW, gate.offer(LineKind.BARK, 0L, "hi"));
        assertEquals(0, gate.suppressed());
    }

    @Test
    void markQuiet_holdsUntilTheWindowEnds() {
        BarkGate<String> gate = new BarkGate<>();
        gate.markQuiet(HIT_TICK);

        assertTrue(gate.inQuietWindow(WINDOW_END - 1));
        assertFalse(gate.inQuietWindow(WINDOW_END));
    }

    @Test
    void markQuiet_extendsButNeverShortensTheWindow() {
        BarkGate<String> gate = new BarkGate<>();
        gate.markQuiet(HIT_TICK);
        gate.markQuiet(HIT_TICK - 500L);

        assertTrue(gate.inQuietWindow(WINDOW_END - 1));
    }

    @Test
    void offer_holdsFirstLine_inTheEmptySlot() {
        BarkGate<String> gate = new BarkGate<>();
        gate.markQuiet(HIT_TICK);

        assertEquals(BarkGate.Outcome.HELD, gate.offer(LineKind.BARK, HIT_TICK, "bark"));
    }

    @Test
    void release_givesNothing_whileWindowIsOpen() {
        BarkGate<String> gate = new BarkGate<>();
        gate.markQuiet(HIT_TICK);
        gate.offer(LineKind.BARK, HIT_TICK, "bark");

        assertTrue(gate.release(WINDOW_END - 1).isEmpty());
    }

    @Test
    void release_speaksTheHeldLineOnce_afterTheWindow() {
        BarkGate<String> gate = new BarkGate<>();
        gate.markQuiet(HIT_TICK);
        gate.offer(LineKind.BARK, HIT_TICK, "bark");

        BarkGate.Deferred<String> released = gate.release(WINDOW_END).orElseThrow();

        assertEquals("bark", released.speech());
        assertEquals(LineKind.BARK, released.kind());
        assertTrue(gate.release(WINDOW_END + 1).isEmpty());
    }

    @Test
    void higherKind_replacesTheWaitingLine() {
        BarkGate<String> gate = new BarkGate<>();
        gate.markQuiet(HIT_TICK);
        gate.offer(LineKind.BARK, HIT_TICK, "bark");

        assertEquals(BarkGate.Outcome.REPLACED, gate.offer(LineKind.HINT, HIT_TICK + 1, "hint"));
        assertEquals("hint", gate.release(WINDOW_END).orElseThrow().speech());
    }

    @Test
    void lowerKind_isDropped_andTheWaitingLineStays() {
        BarkGate<String> gate = new BarkGate<>();
        gate.markQuiet(HIT_TICK);
        gate.offer(LineKind.BARK, HIT_TICK, "bark");

        assertEquals(BarkGate.Outcome.DROPPED, gate.offer(LineKind.MUTTER, HIT_TICK + 1, "mutter"));
        assertEquals("bark", gate.release(WINDOW_END).orElseThrow().speech());
    }

    @Test
    void sameKind_mergesAndCountsUp_keepingTheFirstLine() {
        BarkGate<String> gate = new BarkGate<>();
        gate.markQuiet(HIT_TICK);
        gate.offer(LineKind.BARK, HIT_TICK, "first");

        assertEquals(BarkGate.Outcome.MERGED, gate.offer(LineKind.BARK, HIT_TICK + 1, "second"));
        assertEquals(BarkGate.Outcome.MERGED, gate.offer(LineKind.BARK, HIT_TICK + 2, "third"));
        assertEquals(2, gate.suppressed());

        BarkGate.Deferred<String> released = gate.release(WINDOW_END).orElseThrow();
        assertEquals("first", released.speech());
        assertEquals(2, released.suppressed());
    }

    @Test
    void release_dropsALineOlderThanMaxAge() {
        BarkGate<String> gate = new BarkGate<>();
        gate.markQuiet(HIT_TICK);
        gate.offer(LineKind.HINT, HIT_TICK, "hint");

        assertTrue(gate.release(HIT_TICK + BarkGate.MAX_AGE_TICKS + 1).isEmpty());
    }

    @Test
    void release_keepsALineExactlyAtMaxAge() {
        BarkGate<String> gate = new BarkGate<>();
        gate.markQuiet(HIT_TICK);
        gate.offer(LineKind.HINT, HIT_TICK, "hint");

        assertTrue(gate.release(HIT_TICK + BarkGate.MAX_AGE_TICKS).isPresent());
    }

    @Test
    void clear_forgetsTheWaitingLineAndTheWindow() {
        BarkGate<String> gate = new BarkGate<>();
        gate.markQuiet(HIT_TICK);
        gate.offer(LineKind.BARK, HIT_TICK, "bark");

        gate.clear();

        assertTrue(gate.release(WINDOW_END).isEmpty());
        assertFalse(gate.inQuietWindow(HIT_TICK));
        assertEquals(0, gate.suppressed());
    }

    @Test
    void offer_rejectsKindsThatAreNotUnprompted() {
        BarkGate<String> gate = new BarkGate<>();
        gate.markQuiet(HIT_TICK);

        assertThrows(IllegalArgumentException.class, () -> gate.offer(LineKind.HURT, HIT_TICK, "ouch"));
    }
}
