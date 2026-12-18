package io.github.luneto10.machiavillager.domain.bridge;

import java.util.Objects;
import java.util.UUID;

/**
 * Backend gives a soldier a name. The mod refuses a soldier it cannot find, one that already has a name and a name
 * that breaks the rule.
 *
 * @param requestId the action id the status messages will reference
 * @param soldier the soldier, as the soldier_recruited event gave it
 * @param name the name, 1 to 24 characters
 * @param timeoutMs how long the mod may take before giving up
 */
public record NameSoldierAction(String requestId, UUID soldier, String name, int timeoutMs) implements BridgeMessage {

    /** Null checks only. The schema bounds the name. */
    public NameSoldierAction {
        Objects.requireNonNull(requestId, "request_id");
        Objects.requireNonNull(soldier, "soldier_uuid");
        Objects.requireNonNull(name, "name");
    }
}
