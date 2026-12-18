package io.github.luneto10.machiavillager.domain.debt;

/**
 * What a player still owes him, as a meeting states it: the total and what was already paid.
 *
 * @param owed the emeralds owed in total
 * @param paid the emeralds already paid
 */
public record DebtOwed(int owed, int paid) {

    /** The emeralds still owed. */
    public int remaining() {
        return owed - paid;
    }
}
