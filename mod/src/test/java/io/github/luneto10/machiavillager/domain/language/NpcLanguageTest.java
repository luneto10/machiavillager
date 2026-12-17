package io.github.luneto10.machiavillager.domain.language;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NpcLanguageTest {

    @Test
    void readsPortugueseAndEnglishTags() {
        assertEquals(NpcLanguage.PORTUGUESE_BR, NpcLanguage.fromTag("pt-BR"));
        assertEquals(NpcLanguage.ENGLISH, NpcLanguage.fromTag("en"));
    }

    @Test
    void unknownOrMissingTagIsEnglish() {
        assertEquals(NpcLanguage.ENGLISH, NpcLanguage.fromTag("fr"));
        assertEquals(NpcLanguage.ENGLISH, NpcLanguage.fromTag(null));
    }

    @Test
    void profanityWireValuesAreLowercaseAndDefaultToMild() {
        assertEquals("full", Profanity.FULL.wire());
        assertEquals(Profanity.OFF, Profanity.fromWire("off"));
        assertEquals(Profanity.MILD, Profanity.fromWire("nope"));
    }
}
