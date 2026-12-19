package io.github.luneto10.machiavillager.domain.ledger;

import io.github.luneto10.machiavillager.domain.bridge.LedgerFacts;
import io.github.luneto10.machiavillager.domain.debt.DebtRules;

/**
 * What he has counted about one player: how often they killed him, what they gave and paid, and when they were
 * first and last seen, in world days. Immutable: every change returns a new ledger.
 *
 * @param killedHim how many times this player killed him
 * @param giftsAccepted how many pumpkin pies he accepted from them
 * @param requestsDelivered how many of their requests were paid in full
 * @param requestsFailed how many of their requests ran out unpaid
 * @param playerDeaths how many times this player died
 * @param firstMetDay the world day they first joined
 * @param lastSeenDay the world day they last left
 */
public record PlayerLedger(
        int killedHim,
        int giftsAccepted,
        int requestsDelivered,
        int requestsFailed,
        int playerDeaths,
        int firstMetDay,
        int lastSeenDay) {

    /** Days away at least this long, when the player joins again, make it a return he remarks on. */
    public static final int ABSENCE_DAYS = 3;

    /** Whether he has a deed against this player to talk about: he killed him, or left a request unpaid. */
    public boolean hasMisdeeds() {
        return killedHim > 0 || requestsFailed > 0;
    }

    /** The ledger of a player met for the first time on this day. Every count starts at zero. */
    public static PlayerLedger firstMet(int day) {
        return new PlayerLedger(0, 0, 0, 0, 0, day, day);
    }

    /** The world day of a game time, counted on the overworld so every dimension agrees. */
    public static int dayOf(long gameTime) {
        return (int) (gameTime / DebtRules.TICKS_PER_DAY);
    }

    public PlayerLedger withKilledHim() {
        return new PlayerLedger(killedHim + 1, giftsAccepted, requestsDelivered, requestsFailed, playerDeaths,
                firstMetDay, lastSeenDay);
    }

    public PlayerLedger withGift() {
        return new PlayerLedger(killedHim, giftsAccepted + 1, requestsDelivered, requestsFailed, playerDeaths,
                firstMetDay, lastSeenDay);
    }

    public PlayerLedger withRequestDelivered() {
        return new PlayerLedger(killedHim, giftsAccepted, requestsDelivered + 1, requestsFailed, playerDeaths,
                firstMetDay, lastSeenDay);
    }

    public PlayerLedger withRequestFailed() {
        return new PlayerLedger(killedHim, giftsAccepted, requestsDelivered, requestsFailed + 1, playerDeaths,
                firstMetDay, lastSeenDay);
    }

    public PlayerLedger withPlayerDeath() {
        return new PlayerLedger(killedHim, giftsAccepted, requestsDelivered, requestsFailed, playerDeaths + 1,
                firstMetDay, lastSeenDay);
    }

    /** The player left on this day: the day is kept for the next join. */
    public PlayerLedger leftOn(int day) {
        return new PlayerLedger(killedHim, giftsAccepted, requestsDelivered, requestsFailed, playerDeaths,
                firstMetDay, day);
    }

    /** Whether joining on this day comes after being away long enough to be remarked on. */
    public boolean returnsOn(int day) {
        return day - lastSeenDay >= ABSENCE_DAYS;
    }

    /** The counts and the days since the first meeting and the last seen, as the backend reads them on this day. */
    public LedgerFacts facts(int today) {
        return new LedgerFacts(
                killedHim,
                giftsAccepted,
                requestsDelivered,
                requestsFailed,
                playerDeaths,
                today - firstMetDay,
                today - lastSeenDay);
    }
}
