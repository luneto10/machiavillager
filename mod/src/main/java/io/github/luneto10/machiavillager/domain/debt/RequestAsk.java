package io.github.luneto10.machiavillager.domain.debt;

import java.util.Objects;

/**
 * A new request a summoned talk asks for: the item, and how many of it. The backend sets the deadline and tracks it.
 *
 * @param item the item asked for
 * @param amount how many of it, from {@link #MIN_AMOUNT} to {@link #MAX_AMOUNT}
 */
public record RequestAsk(DebtItem item, int amount) {
    public static final int MIN_AMOUNT = 1;
    public static final int MAX_AMOUNT = 64;

    public RequestAsk {
        Objects.requireNonNull(item, "item");
        if (amount < MIN_AMOUNT || amount > MAX_AMOUNT) {
            throw new IllegalArgumentException("amount must be between 1 and 64");
        }
    }
}
