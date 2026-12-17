package io.github.luneto10.machiavillager.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WorldIdTest {

    @Test
    void of_joinsLevelNameAndSeedWithADash() {
        assertEquals("New World-1234567890", WorldId.of("New World", 1234567890L));
    }

    @Test
    void of_keepsAnEmptyNameAsAnEmptyPart() {
        assertEquals("-42", WorldId.of("", 42L));
    }

    @Test
    void of_cutsAVeryLongNameSoTheWholeIdFitsAndKeepsTheSeed() {
        String id = WorldId.of("x".repeat(300), 7L);

        assertEquals(WorldId.MAX_LENGTH, id.length());
        assertTrue(id.endsWith("-7"));
    }

    @Test
    void of_keepsOddCharactersAsTheyAre() {
        assertEquals("Mundo: ç/ñ & 🌍-9", WorldId.of("Mundo: ç/ñ & 🌍", 9L));
    }
}
