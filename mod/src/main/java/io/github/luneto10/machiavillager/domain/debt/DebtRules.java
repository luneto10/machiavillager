package io.github.luneto10.machiavillager.domain.debt;

import io.github.luneto10.machiavillager.domain.story.Phase;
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

    /** The most times the base cost a repeated failure can reach. */
    public static final int MAX_OVERDUE_MULTIPLIER = 3;
    /** How often the deadlines are checked: once a second, which is cheap and still on time. */
    public static final long DEADLINE_CHECK_TICKS = 20L;

    /** The deadline of a debt that already ran out in war: it stays owed, and marks the debtor until paid. */
    public static final long DEFAULTED = Long.MAX_VALUE;
    /** The most one request can ask for, interest included. */
    public static final int MAX_OWED = 64;

    /** A loyal player deserts on every third delivery missed, counted over the whole world. */
    public static final int MISSES_TO_DESERT = 3;

    private DebtRules() {}

    /** Whether this many missed deliveries ends a loyal player's loyalty. */
    public static boolean deserts(int missed) {
        return missed > 0 && missed % MISSES_TO_DESERT == 0;
    }

    /** What is collected for this much left unpaid: the debt and half again in interest, rounded up. */
    public static int withInterest(int remaining) {
        return Math.min(MAX_OWED, remaining + (remaining + 1) / 2);
    }

    /** One payment: how many items were taken from the stack, and the debt after them. */
    public record Payment(int taken, Debt debt) {}

    /** A new request that runs out {@code days} Minecraft days after {@code now}. */
    public static Debt open(
            int goalId, UUID debtor, String debtorName, String item, int owed, int days, long now) {
        return new Debt(goalId, debtor, debtorName, item, owed, 0, now + days * TICKS_PER_DAY);
    }

    /** Takes the items of a stack toward the debt: as many as the stack holds, up to what is still owed. */
    public static Payment pay(Debt debt, int stack) {
        int taken = Math.min(Math.max(stack, 0), debt.remaining());
        Debt after = new Debt(debt.goalId(), debt.debtor(), debt.debtorName(), debt.item(), debt.owed(),
                debt.paid() + taken, debt.dueTick());
        return new Payment(taken, after);
    }

    /**
     * His affinity for a debtor after the debt ran out, never below zero. From the proposal on a player who failed before pays more for each earlier failure, up to
     * {@link #MAX_OVERDUE_MULTIPLIER} times the base. Before it, only the rebuke: every failure costs the base.
     */
    public static int affinityAfterOverdue(int affinity, int failedBefore, Phase phase) {
        int multiplier = phase.ordinal() >= Phase.PROPOSAL.ordinal()
                ? Math.min(1 + Math.max(0, failedBefore), MAX_OVERDUE_MULTIPLIER)
                : 1;
        return Math.max(0, affinity - DEBT_OVERDUE_AFFINITY * multiplier);
    }
}
