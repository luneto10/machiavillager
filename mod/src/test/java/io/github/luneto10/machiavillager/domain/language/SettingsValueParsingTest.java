package io.github.luneto10.machiavillager.domain.language;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class SettingsValueParsingTest {

    @Test
    void unknownLanguage_isRejected() {
        assertTrue(NpcLanguage.parseTag("fr").isEmpty());
    }

    @Test
    void knownLanguage_isAccepted() {
        assertEquals(Optional.of(NpcLanguage.PORTUGUESE_BR), NpcLanguage.parseTag("pt-BR"));
    }

    @Test
    void unknownProfanity_isRejected() {
        assertTrue(Profanity.parseWire("loud").isEmpty());
    }

    @Test
    void knownProfanity_isAccepted() {
        assertEquals(Optional.of(Profanity.FULL), Profanity.parseWire("full"));
    }
}
