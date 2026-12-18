package io.github.luneto10.machiavillager.domain.debt;

import java.util.Objects;

/**
 * The mark he keeps on a player after their request ended, until he next speaks of it. A failed request keeps the
 * amount still owed; a delivered one keeps the whole amount. Immutable.
 *
 * @param outcome whether the request failed or was delivered
 * @param item the item of the request
 * @param amount the amount still owed when it failed, or the whole amount when it was delivered
 */
public record LastRequest(RequestOutcome outcome, DebtItem item, int amount) {
    public LastRequest {
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(item, "item");
        if (amount < 0) {
            throw new IllegalArgumentException("amount must not be negative");
        }
    }

    /** The mark a request leaves when it runs out: the item and what was still owed. */
    public static LastRequest failed(Debt debt) {
        return new LastRequest(RequestOutcome.FAILED, debt.item(), debt.remaining());
    }

    /** The mark a request leaves when it is paid off: the item and the whole amount. */
    public static LastRequest delivered(Debt debt) {
        return new LastRequest(RequestOutcome.DELIVERED, debt.item(), debt.owed());
    }

    /** The outcome as the next meeting states it. */
    public RequestNews news() {
        return new RequestNews(item, outcome);
    }
}
