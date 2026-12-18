package io.github.luneto10.machiavillager.domain.debt;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DebtOwedTest {

    @Test
    void remaining_isOwedMinusPaid() {
        assertEquals(8, new DebtOwed("minecraft:bread", 12, 4).remaining());
    }
}
