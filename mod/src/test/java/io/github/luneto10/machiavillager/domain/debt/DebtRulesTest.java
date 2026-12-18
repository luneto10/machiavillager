package io.github.luneto10.machiavillager.domain.debt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class DebtRulesTest {

    private static final UUID DEBTOR = UUID.fromString("0c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");

    @Test
    void open_setsTheDeadlineTheGivenDaysOut() {
        Debt debt = DebtRules.open(3, DEBTOR, "Luciano", "minecraft:bread", 12, 3, 1_000L);

        assertEquals(1_000L + 3 * 24_000L, debt.dueTick());
        assertEquals("minecraft:bread", debt.item());
        assertEquals(0, debt.paid());
        assertEquals(12, debt.remaining());
    }

    @Test
    void pay_takesOnlyWhatTheStackHoldsWhenPartial() {
        Debt debt = DebtRules.open(3, DEBTOR, "Luciano", "minecraft:bread", 12, 2, 0L);

        DebtRules.Payment payment = DebtRules.pay(debt, 5);

        assertEquals(5, payment.taken());
        assertEquals(7, payment.debt().remaining());
        assertTrue(payment.debt().open());
    }

    @Test
    void pay_takesOnlyWhatIsOwedWhenTheStackIsLarger() {
        Debt debt = DebtRules.open(3, DEBTOR, "Luciano", "minecraft:bread", 12, 2, 0L);

        DebtRules.Payment payment = DebtRules.pay(debt, 64);

        assertEquals(12, payment.taken());
        assertEquals(0, payment.debt().remaining());
        assertFalse(payment.debt().open());
    }

    @Test
    void pay_leavesTheOriginalDebtUntouched() {
        Debt debt = DebtRules.open(3, DEBTOR, "Luciano", "minecraft:bread", 12, 2, 0L);

        DebtRules.pay(debt, 5);

        assertEquals(0, debt.paid());
    }

    @Test
    void debt_refusesMorePaidThanOwed() {
        assertThrows(IllegalArgumentException.class,
                () -> new Debt(3, DEBTOR, "Luciano", "minecraft:bread", 5, 6, 0L));
    }

    @Test
    void overdue_onlyWhenOpenAndPastDue() {
        Debt debt = DebtRules.open(3, DEBTOR, "Luciano", "minecraft:bread", 12, 1, 0L);
        long due = debt.dueTick();

        assertFalse(debt.overdue(due - 1));
        assertTrue(debt.overdue(due));
        assertFalse(DebtRules.pay(debt, 12).debt().overdue(due));
    }

    @Test
    void affinityAfterOverdue_losesTenButNeverGoesBelowZero() {
        assertEquals(60, DebtRules.affinityAfterOverdue(70));
        assertEquals(0, DebtRules.affinityAfterOverdue(4));
    }
}
