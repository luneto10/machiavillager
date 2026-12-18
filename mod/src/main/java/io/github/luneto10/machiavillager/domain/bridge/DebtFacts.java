package io.github.luneto10.machiavillager.domain.bridge;


/**
 * The facts a debt event carries: the request, the item, what was paid just now, and what is still owed.
 *
 * @param goalId the backend request the debt belongs to
 * @param item the item owed
 * @param amount the amount paid just now; 0 for an overdue debt, which has no payment
 * @param remaining the amount still owed after the event
 */
public record DebtFacts(int goalId, String item, int amount, int remaining) {}
