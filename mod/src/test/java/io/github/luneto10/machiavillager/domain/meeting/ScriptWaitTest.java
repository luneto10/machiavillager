package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ScriptWaitTest {
    private static final int WARNING = MeetingRules.WARNING_TICKS;

    // Each row: ticks in warning, talk requested, script stored, extra ticks past the warning, expected pull.
    @ParameterizedTest(name = "ticks={0} requested={1} stored={2} extra={3} -> pull={4}")
    @CsvSource({
        // Never earlier than the warning, even with nothing to wait for.
        "59,false,false,0,false",
        "59,true,true,0,false",
        // No talk asked for (bridge down): pull exactly at the end of the warning.
        "60,false,false,0,true",
        // Script already stored: pull at once, no extra delay.
        "60,true,true,0,true",
        "61,true,true,1,true",
        // Script late: keep waiting in the extra budget.
        "60,true,false,0,false",
        "219,true,false,159,false",
        // Extra budget exhausted: pull anyway and let the fallback speak.
        "220,true,false,160,true",
    })
    void shouldPull_followsTheWarningRequestedScriptAndBudget(
            int ticks, boolean requested, boolean stored, int extra, boolean expected) {
        // The extra ticks are passed in explicitly, as the meeting computes them from its own tick count.
        assertEquals(expected, ScriptWait.shouldPull(ticks, WARNING, requested, stored, extra));
    }
}
