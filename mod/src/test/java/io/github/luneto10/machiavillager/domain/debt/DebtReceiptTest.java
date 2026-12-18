package io.github.luneto10.machiavillager.domain.debt;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import org.junit.jupiter.api.Test;

class DebtReceiptTest {
    @Test
    void partPayment_saysWhatCameInAndWhatIsLeft() {
        assertEquals(
                "3 pães, anotado. Faltam 3 de 6. Não esqueço.",
                DebtReceipt.line(NpcLanguage.PORTUGUESE_BR, "minecraft:bread", 3, 3, 6));
    }

    @Test
    void fullPayment_saysItIsAllIn() {
        assertEquals(
                "All 8 emerald, delivered. See, that did not hurt.",
                DebtReceipt.line(NpcLanguage.ENGLISH, "minecraft:emerald", 8, 0, 8));
    }
}
