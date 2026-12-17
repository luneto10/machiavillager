package io.github.luneto10.machiavillager.domain.bridge;

import java.util.List;
import java.util.Objects;

/**
 * Backend sends his whole black book. The list replaces every note he keeps; it is never appended to.
 *
 * @param requestId the action id the status messages will reference
 * @param entries the notes, zero to sixteen; copied so the caller cannot change them later
 * @param timeoutMs how long the mod may take before giving up
 */
public record DeliverBlackBookAction(String requestId, List<BookEntry> entries, int timeoutMs)
        implements BridgeMessage {

    /** Null checks, then a copy of the notes. The schema bounds the count and the text. */
    public DeliverBlackBookAction {
        Objects.requireNonNull(requestId, "request_id");
        entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
    }
}
