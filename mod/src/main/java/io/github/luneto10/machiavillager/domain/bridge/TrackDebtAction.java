package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.debt.DebtItem;
import java.util.Objects;

/**
 * Backend starts a request: the named player owes him the item, and the mod tracks the payments and the deadline.
 *
 * @param requestId the action id the status messages will reference
 * @param goalId the backend request, echoed back in the debt events
 * @param playerName the debtor's name, found online or in the name cache; refused when neither knows it
 * @param item the item asked for
 * @param amount the amount asked for, from 1 to 64
 * @param days the days before it runs out, from 1 to 7
 * @param timeoutMs how long the mod may take before giving up
 */
public record TrackDebtAction(
        String requestId, int goalId, String playerName, DebtItem item, int amount, int days, int timeoutMs)
        implements BridgeMessage {

    /** Null checks only: the schema checks the id, the ranges and the name length. */
    public TrackDebtAction {
        Objects.requireNonNull(requestId, "request_id");
        Objects.requireNonNull(playerName, "player_name");
        Objects.requireNonNull(item, "item");
    }
}
