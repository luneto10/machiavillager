package io.github.luneto10.machiavillager.domain.bridge;

/**
 * The ledger as the backend reads it on the day it is sent: the counts, and the days since the first meeting and
 * the last time the player was seen. Pure record, sent as the optional ledger object.
 *
 * @param killedHim how many times the player killed him
 * @param giftsAccepted how many pumpkin pies he accepted from the player
 * @param requestsDelivered how many requests of the player were paid in full
 * @param requestsFailed how many requests of the player ran out unpaid
 * @param playerDeaths how many times the player died
 * @param daysSinceFirstMet days since the player was first seen, 0 or more
 * @param daysSinceLastSeen days since the player last left, 0 or more
 */
public record LedgerFacts(
        int killedHim,
        int giftsAccepted,
        int requestsDelivered,
        int requestsFailed,
        int playerDeaths,
        int daysSinceFirstMet,
        int daysSinceLastSeen) {}
