package io.github.luneto10.machiavillager.domain.debt;

import java.util.Objects;
import java.util.UUID;

/**
 * Emeralds a player owes him, tracked from the backend goal that made it. Immutable: a payment returns a new Debt.
 *
 * @param goalId the backend goal the debt belongs to, echoed back in every debt event
 * @param debtor the player who owes him
 * @param debtorName the debtor's name, for the events the server sends
 * @param owed the emeralds owed in total, from 1 to 640
 * @param paid the emeralds paid so far, never more than owed
 * @param dueTick the game tick the debt runs out
 */
public record Debt(int goalId, UUID debtor, String debtorName, int owed, int paid, long dueTick) {

    /** Null checks and the amounts; a debt is never created with nothing owed. */
    public Debt {
        Objects.requireNonNull(debtor, "debtor");
        Objects.requireNonNull(debtorName, "debtorName");
        if (owed < 1 || paid < 0 || paid > owed) {
            throw new IllegalArgumentException("paid must be between 0 and owed, and owed at least 1");
        }
    }

    /** The emeralds still owed. Zero once paid in full. */
    public int remaining() {
        return owed - paid;
    }

    /** Whether anything is still owed. */
    public boolean open() {
        return remaining() > 0;
    }

    /** Whether the debt is still open and its deadline has come. */
    public boolean overdue(long tick) {
        return open() && tick >= dueTick;
    }
}
