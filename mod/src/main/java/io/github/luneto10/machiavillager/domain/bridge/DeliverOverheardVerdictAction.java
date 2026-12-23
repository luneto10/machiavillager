package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;
import java.util.Objects;
import java.util.UUID;

/**
 * Backend says which way a player's overheard words lean on his rule. The mod decides what follows.
 *
 * @param requestId the action id the status messages will reference
 * @param player the player the informant overheard
 * @param verdict for him, against him or neither
 * @param timeoutMs how long the mod may take before giving up
 */
public record DeliverOverheardVerdictAction(String requestId, UUID player, MeetingAnswer verdict, int timeoutMs)
        implements BridgeMessage {

    /** Null checks only: the schema bounds the values. */
    public DeliverOverheardVerdictAction {
        Objects.requireNonNull(requestId, "request_id");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(verdict, "verdict");
    }
}
