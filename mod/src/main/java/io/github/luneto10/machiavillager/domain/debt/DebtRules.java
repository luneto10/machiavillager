package io.github.luneto10.machiavillager.domain.debt;

import java.util.UUID;

/**
 * The rules of a request: how long it runs, how a payment is taken and what an overdue one costs. Pure Java.
 */
public final class DebtRules {
    /** Game ticks in one Minecraft day. */
    public static final long TICKS_PER_DAY = 24_000L;
    /** The fewest days a request may run. */
    public static final int MIN_DAYS = 1;
    /** The most days a request may run. */
    public static final int MAX_DAYS = 7;
    /** How much his affinity for a debtor drops when the debt runs out unpaid. */
    public static final int DEBT_OVERDUE_AFFINITY = 10;
    /** How often the deadlines are checked: once a second, which is cheap and still on time. */
    public static final long DEADLINE_CHECK_TICKS = 20L;

    private DebtRules() {}

    /** One payment: how many items were taken from the stack, and the debt after them. */
    public record Payment(int taken, Debt debt) {}

    /** A new request that runs out {@code days} Minecraft days after {@code now}. */
    public static Debt open(
            int goalId, UUID debtor, String debtorName, DebtItem item, int owed, int days, long now) {
        return new Debt(goalId, debtor, debtorName, item, owed, 0, now + days * TICKS_PER_DAY);
    }

    /** Takes the items of a stack toward the debt: as many as the stack holds, up to what is still owed. */
    public static Payment pay(Debt debt, int stack) {
        int taken = Math.min(Math.max(stack, 0), debt.remaining());
        Debt after = new Debt(debt.goalId(), debt.debtor(), debt.debtorName(), debt.item(), debt.owed(),
                debt.paid() + taken, debt.dueTick());
        return new Payment(taken, after);
    }

    /** His affinity for a debtor after the debt ran out: lowered, never below zero. */
    public static int affinityAfterOverdue(int affinity) {
        return Math.max(0, affinity - DEBT_OVERDUE_AFFINITY);
    }
}
