package io.github.luneto10.machiavillager.domain.bridge;

import java.util.Objects;

/**
 * Backend starts a debt: the named player owes him the emeralds, and the mod tracks the payments and the deadline.
 *
 * @param requestId the action id the status messages will reference
 * @param goalId the backend goal the debt belongs to, echoed back in the debt events
 * @param playerName the debtor's name, found online or in the name cache; refused when neither knows it
 * @param emeralds the emeralds owed, from 1 to 640
 * @param timeoutMs how long the mod may take before giving up
 */
public record TrackDebtAction(String requestId, int goalId, String playerName, int emeralds, int timeoutMs)
        implements BridgeMessage {

    /** Null checks only: the schema checks the id, the range and the name length. */
    public TrackDebtAction {
        Objects.requireNonNull(requestId, "request_id");
        Objects.requireNonNull(playerName, "player_name");
    }
}
