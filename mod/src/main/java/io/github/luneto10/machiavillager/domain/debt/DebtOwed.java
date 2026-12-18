package io.github.luneto10.machiavillager.domain.debt;

import java.util.Objects;

/**
 * What a player still owes him, as a meeting states it: the item, the total and what was already paid.
 *
 * @param item the item owed
 * @param owed the amount owed in total
 * @param paid the amount already paid
 */
public record DebtOwed(DebtItem item, int owed, int paid) {

    /** Null check only: the amounts are checked by the debt they came from. */
    public DebtOwed {
        Objects.requireNonNull(item, "item");
    }

    /** The amount still owed. */
    public int remaining() {
        return owed - paid;
    }
}
