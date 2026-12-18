package io.github.luneto10.machiavillager.domain.bridge;

/**
 * The facts a debt event carries: the goal, what was paid just now, and what is still owed.
 *
 * @param goalId the backend goal the debt belongs to
 * @param amount the emeralds paid just now; 0 for an overdue debt, which has no payment
 * @param remaining the emeralds still owed after the event
 */
public record DebtFacts(int goalId, int amount, int remaining) {}
