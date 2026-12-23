package io.github.luneto10.machiavillager.domain.debt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CollectionTest {

    @Test
    void interest_isHalfAgainRoundedUpAndCapped() {
        assertEquals(2, DebtRules.withInterest(1));
        assertEquals(15, DebtRules.withInterest(10));
        assertEquals(DebtRules.MAX_OWED, DebtRules.withInterest(60));
    }

    @Test
    void everyThirdMiss_deserts() {
        assertFalse(DebtRules.deserts(2));
        assertTrue(DebtRules.deserts(3));
        assertFalse(DebtRules.deserts(4));
        assertTrue(DebtRules.deserts(6));
    }

    @Test
    void aDefaultedDebt_neverLapsesAgain() {
        Debt debt = new Debt(1, UUID.randomUUID(), "Ana", "minecraft:bread", 5, 0, DebtRules.DEFAULTED);

        assertTrue(debt.defaulted());
        assertFalse(debt.overdue(Long.MAX_VALUE - 1));
    }

    @Test
    void theSpeech_saysWhatWasTakenAndWhatIsLeft() {
        var lines = CollectionSpeech.collected(NpcLanguage.PORTUGUESE_BR, "Ana", "minecraft:bread", 4, 2);

        assertTrue(lines.get(1).contains("4 pães"));
        assertTrue(lines.get(2).contains("2 pães"));
    }
}
