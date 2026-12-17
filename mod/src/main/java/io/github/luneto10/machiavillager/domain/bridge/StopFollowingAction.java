package io.github.luneto10.machiavillager.domain.bridge;

import java.util.Objects;
import java.util.UUID;

/**
 * Backend asks him to stop following the player who called him off. The mod checks that this player is the one he
 * follows, so the backend cannot end another player's follow.
 *
 * @param requestId the action id the status messages will reference
 * @param player the player who asks him to stop
 * @param timeoutMs how long the mod may take before giving up
 */
public record StopFollowingAction(String requestId, UUID player, int timeoutMs) implements BridgeMessage {

    /** Null checks only: the schema checks the id and the timeout. */
    public StopFollowingAction {
        Objects.requireNonNull(requestId, "request_id");
        Objects.requireNonNull(player, "player");
    }
}
