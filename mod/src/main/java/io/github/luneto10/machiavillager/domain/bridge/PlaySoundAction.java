package io.github.luneto10.machiavillager.domain.bridge;

import java.util.Objects;

/**
 * Backend asks him to play one sound at his position. The name is kept as sent: an unknown name is refused by the
 * executor as invalid_sound, not dropped while decoding.
 *
 * @param requestId the action id the status messages will reference
 * @param sound the wire name of the sound, such as "bell"
 * @param timeoutMs how long the mod may take before giving up
 */
public record PlaySoundAction(String requestId, String sound, int timeoutMs) implements BridgeMessage {

    /** Null checks only: the schema checks the id and the timeout. */
    public PlaySoundAction {
        Objects.requireNonNull(requestId, "request_id");
        Objects.requireNonNull(sound, "sound");
    }
}
