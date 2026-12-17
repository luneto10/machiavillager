package io.github.luneto10.machiavillager.domain.lines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PendingSpeechTest {
    private static final LineKey KEY = new LineKey(LineKind.HURT, Phase.SEEDS, Mood.CALM, AffinityBand.NEUTRAL, LineSituation.NONE);
    private static final LineKey OTHER_KEY = new LineKey(LineKind.HURT, Phase.SEEDS, Mood.CALM, AffinityBand.DESPISED, LineSituation.NONE);
    private static final long EXPIRES_AT = 100L;

    @Test
    void claim_returnsTheValueOnce() {
        PendingSpeech<String> pending = new PendingSpeech<>();
        pending.park(KEY, "hello", EXPIRES_AT);

        assertEquals(Optional.of("hello"), pending.claim(KEY, 50L));
        assertEquals(Optional.empty(), pending.claim(KEY, 50L));
    }

    @Test
    void claim_isEmpty_whenNothingWaits() {
        PendingSpeech<String> pending = new PendingSpeech<>();

        assertEquals(Optional.empty(), pending.claim(KEY, 0L));
    }

    @Test
    void claim_stillValidOneTickBeforeExpiry_andEmptyAtExpiry() {
        PendingSpeech<String> early = new PendingSpeech<>();
        early.park(KEY, "hello", EXPIRES_AT);
        PendingSpeech<String> onTime = new PendingSpeech<>();
        onTime.park(KEY, "hello", EXPIRES_AT);

        assertEquals(Optional.of("hello"), early.claim(KEY, EXPIRES_AT - 1));
        assertEquals(Optional.empty(), onTime.claim(KEY, EXPIRES_AT));
    }

    @Test
    void expiredWaiter_isDroppedSilently() {
        PendingSpeech<String> pending = new PendingSpeech<>();
        pending.park(KEY, "hello", EXPIRES_AT);

        assertEquals(Optional.empty(), pending.claim(KEY, EXPIRES_AT + 500L));
        assertEquals(Optional.empty(), pending.claim(KEY, 0L));
    }

    @Test
    void secondWait_forSameKey_replacesTheFirst() {
        PendingSpeech<String> pending = new PendingSpeech<>();
        pending.park(KEY, "first", EXPIRES_AT);
        pending.park(KEY, "second", EXPIRES_AT);

        assertEquals(Optional.of("second"), pending.claim(KEY, 0L));
    }

    @Test
    void waiters_areKeptPerKey() {
        PendingSpeech<String> pending = new PendingSpeech<>();
        pending.park(KEY, "neutral", EXPIRES_AT);

        assertFalse(pending.claim(OTHER_KEY, 0L).isPresent());
        assertTrue(pending.claim(KEY, 0L).isPresent());
    }

    @Test
    void clear_forgetsEveryWaiter() {
        PendingSpeech<String> pending = new PendingSpeech<>();
        pending.park(KEY, "hello", EXPIRES_AT);

        pending.clear();

        assertEquals(Optional.empty(), pending.claim(KEY, 0L));
    }
}
