package io.github.luneto10.machiavillager.domain.informant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import org.junit.jupiter.api.Test;

class VerdictRulesTest {

    @Test
    void theFine_isHalfRoundedUp() {
        assertEquals(0, VerdictRules.fine(0));
        assertEquals(1, VerdictRules.fine(1));
        assertEquals(4, VerdictRules.fine(7));
    }

    @Test
    void everyLine_isShortEnoughForTheChat() {
        VerdictRules.speech("Ana", "no", 4).forEach(line -> {
            assertTrue(line.english().length() <= 110, line.english());
            assertTrue(line.portuguese().length() <= 110, line.portuguese());
        });
    }

    @Test
    void theSpeech_saysWhatWasHeardAndWhatWasTaken() {
        var lines = VerdictRules.speech("Ana", "down with him", 4).stream()
                .map(line -> line.in(NpcLanguage.PORTUGUESE_BR))
                .toList();

        assertTrue(lines.get(1).contains("down with him"));
        assertTrue(lines.get(3).contains("4"));
    }
}
