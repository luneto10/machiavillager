package io.github.luneto10.machiavillager.domain.debt;

/** How a request of his ended: it ran out unpaid, or it was paid off. The wire names are the lowercase constants. */
public enum RequestOutcome {
    FAILED,
    DELIVERED
}
