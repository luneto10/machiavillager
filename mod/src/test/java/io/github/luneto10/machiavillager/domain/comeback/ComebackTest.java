package io.github.luneto10.machiavillager.domain.comeback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import org.junit.jupiter.api.Test;

class ComebackTest {

    @Test
    void thePrice_isNeverTheSameTwiceRunning() {
        for (int last = 0; last < ComebackRules.prices(true); last++) {
            for (int roll = 0; roll < ComebackRules.prices(true) - 1; roll++) {
                int fixed = roll;
                assertNotEquals(last, ComebackRules.draw(true, last, bound -> fixed));
            }
        }
    }

    @Test
    void thePrice_growsEachTimeTheyAreTakenBack() {
        assertEquals(3, ComebackRules.price(true, 0, 0).getFirst().count());
        assertEquals(6, ComebackRules.price(true, 0, 1).getFirst().count());
    }

    @Test
    void theWords_areReadInBothLanguages() {
        assertTrue(ComebackWords.asks("Machi, quero voltar!"));
        assertTrue(ComebackWords.asks("I want to join"));
        assertTrue(ComebackWords.accepts("Sim."));
        assertTrue(ComebackWords.refuses("Não, obrigado"));
        assertFalse(ComebackWords.accepts("simplesmente não"));
    }

    @Test
    void theOffer_namesTheItemsAndTheDays() {
        var lines = ComebackSpeech.offer(
                NpcLanguage.PORTUGUESE_BR, "Ana", false, ComebackRules.price(false, 3, 0));

        assertTrue(lines.get(1).contains("1 coração do mar e 8 conchas de náutilo"), lines.get(1));
        assertTrue(lines.get(1).contains("7 dias"), lines.get(1));
    }
}
