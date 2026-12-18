package io.github.luneto10.machiavillager.domain.language;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PhraseTest {
    @Test
    void picksTheTextOfTheLanguageAndPutsTheNameIn() {
        Phrase phrase = new Phrase("%s holds the Scepter", "%s empunha o Cetro").with("Ana");

        assertEquals("Ana holds the Scepter", phrase.in(NpcLanguage.ENGLISH));
        assertEquals("Ana empunha o Cetro", phrase.in(NpcLanguage.PORTUGUESE_BR));
    }
}
