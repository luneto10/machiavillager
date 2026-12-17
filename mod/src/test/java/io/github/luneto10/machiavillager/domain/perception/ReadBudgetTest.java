package io.github.luneto10.machiavillager.domain.perception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ReadBudgetTest {

    @Test
    void tryCharge_takesBlocksWhileTheyFit() {
        ReadBudget budget = new ReadBudget(100);

        assertTrue(budget.tryCharge(60));
        assertTrue(budget.tryCharge(40));
        assertEquals(100, budget.spent());
    }

    @Test
    void tryCharge_refusesAReadThatWouldPassTheLimitAndTakesNothing() {
        ReadBudget budget = new ReadBudget(100);
        budget.tryCharge(60);

        assertFalse(budget.tryCharge(41));
        assertEquals(60, budget.spent());
    }

    @Test
    void canRead_reportsWithoutTaking() {
        ReadBudget budget = new ReadBudget(100);

        assertTrue(budget.canRead(100));
        assertFalse(budget.canRead(101));
        assertEquals(0, budget.spent());
    }

    @Test
    void constructor_refusesANegativeLimit() {
        assertThrows(IllegalArgumentException.class, () -> new ReadBudget(-1));
    }
}
