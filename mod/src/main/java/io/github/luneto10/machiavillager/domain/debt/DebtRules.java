package io.github.luneto10.machiavillager.domain.debt;

import java.util.UUID;

/** The rules of a debt: how long it lasts, how a payment is taken and what an overdue debt costs. Pure Java. */
public final class DebtRules {
    /** Minecraft days a debt runs before it is overdue. */
    public static final int DEBT_DAYS = 3;
    /** Game ticks in one Minecraft day. */
    public static final long TICKS_PER_DAY = 24_000L;
    /** How long a debt runs, in game ticks. */
    public static final long DEBT_TICKS = DEBT_DAYS * TICKS_PER_DAY;
    /** How much his affinity for a debtor drops when the debt runs out unpaid. */
    public static final int DEBT_OVERDUE_AFFINITY = 10;
    /** How often the deadlines are checked: once a second, which is cheap and still on time. */
    public static final long DEADLINE_CHECK_TICKS = 20L;

    private DebtRules() {}

    /** One payment: how many emeralds were taken from the stack, and the debt after them. */
    public record Payment(int taken, Debt debt) {}

    /** A new debt that runs out {@link #DEBT_TICKS} after {@code now}. */
    public static Debt open(int goalId, UUID debtor, String debtorName, int owed, long now) {
        return new Debt(goalId, debtor, debtorName, owed, 0, now + DEBT_TICKS);
    }

    /** Takes the emeralds of a stack toward the debt: as many as the stack holds, up to what is still owed. */
    public static Payment pay(Debt debt, int stack) {
        int taken = Math.min(Math.max(stack, 0), debt.remaining());
        Debt after = new Debt(
                debt.goalId(), debt.debtor(), debt.debtorName(), debt.owed(), debt.paid() + taken, debt.dueTick());
        return new Payment(taken, after);
    }

    /** His affinity for a debtor after the debt ran out: lowered, never below zero. */
    public static int affinityAfterOverdue(int affinity) {
        return Math.max(0, affinity - DEBT_OVERDUE_AFFINITY);
    }
}
