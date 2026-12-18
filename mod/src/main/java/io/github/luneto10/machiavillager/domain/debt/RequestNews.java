package io.github.luneto10.machiavillager.domain.debt;

import java.util.Objects;

/**
 * How the player's last request ended, as the next meeting states it to the backend. The amount is not sent.
 *
 * @param item the item of that request
 * @param outcome whether it failed or was delivered
 */
public record RequestNews(DebtItem item, RequestOutcome outcome) {
    public RequestNews {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(outcome, "outcome");
    }
}
