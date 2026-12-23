package io.github.luneto10.machiavillager.domain.look;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import org.junit.jupiter.api.Test;

class FaceTest {
    @Test
    void aFreshOffenceBeatsEverything() {
        assertEquals(Face.ANGRY, Face.of(100, Mood.CALM, true));
    }

    @Test
    void lowAffinityDecidesBeforeTheMood() {
        assertEquals(Face.ANGRY, Face.of(19, Mood.CALM, false));
        assertEquals(Face.SUSPICIOUS, Face.of(20, Mood.BORED, false));
        assertEquals(Face.SUSPICIOUS, Face.of(39, Mood.IRRITATED, false));
    }

    @Test
    void otherwiseTheMoodDecides() {
        assertEquals(Face.NORMAL, Face.of(50, Mood.CALM, false));
        assertEquals(Face.MOCKING, Face.of(50, Mood.BORED, false));
        assertEquals(Face.ANGRY, Face.of(59, Mood.IRRITATED, false));
        assertEquals(Face.MOCKING, Face.of(60, Mood.IRRITATED, false));
    }
}
