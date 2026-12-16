package io.github.luneto10.machiavillager.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EnvSettingsTest {
    private static final String VAR = "SOME_SECONDS";
    private static final Duration FALLBACK = Duration.ofSeconds(9);

    @Test
    void missingVariable_usesTheFallback() {
        assertEquals(FALLBACK, EnvSettings.seconds(Map.of(), VAR, FALLBACK));
    }

    @Test
    void wholeSeconds_areRead() {
        assertEquals(Duration.ofSeconds(45), EnvSettings.seconds(Map.of(VAR, "45"), VAR, FALLBACK));
    }

    @Test
    void zero_isAccepted() {
        assertEquals(Duration.ZERO, EnvSettings.seconds(Map.of(VAR, "0"), VAR, FALLBACK));
    }

    @Test
    void surroundingSpaces_areStripped() {
        assertEquals(Duration.ofSeconds(12), EnvSettings.seconds(Map.of(VAR, " 12 "), VAR, FALLBACK));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-5", "1.5", "abc", "", "   ", "1234567890", "+3"})
    void invalidValues_fallBack_withoutThrowing(String raw) {
        assertEquals(FALLBACK, EnvSettings.seconds(Map.of(VAR, raw), VAR, FALLBACK));
    }
}
