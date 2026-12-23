package io.github.luneto10.machiavillager.domain.debt;

import java.util.Objects;
import java.util.UUID;

/**
 * An item a player owes him, tracked from the backend request that asked for it. Immutable: a payment returns a new
 * Debt.
 *
 * @param goalId the backend request the debt belongs to, echoed back in every debt event
 * @param debtor the player who owes him
 * @param debtorName the debtor's name, for the events the server sends
 * @param item the item owed
 * @param owed the amount owed in total, from 1 to 64
 * @param paid the amount paid so far, never more than owed
 * @param dueTick the game tick the request runs out
 */
public record Debt(int goalId, UUID debtor, String debtorName, String item, int owed, int paid, long dueTick) {

    /** Null checks and the amounts; a debt is never created with nothing owed. */
    public Debt {
        Objects.requireNonNull(debtor, "debtor");
        Objects.requireNonNull(debtorName, "debtorName");
        Objects.requireNonNull(item, "item");
        if (owed < 1 || paid < 0 || paid > owed) {
            throw new IllegalArgumentException("paid must be between 0 and owed, and owed at least 1");
        }
    }

    /** The amount still owed. Zero once paid in full. */
    public int remaining() {
        return owed - paid;
    }

    /** Whether this debt already ran out in war and still marks the debtor. */
    public boolean defaulted() {
        return open() && dueTick == DebtRules.DEFAULTED;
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
