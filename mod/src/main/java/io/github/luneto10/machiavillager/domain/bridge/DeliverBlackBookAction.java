package io.github.luneto10.machiavillager.domain.bridge;

import java.util.List;
import java.util.Objects;

/**
 * Backend sends his whole black book. The list replaces every note he keeps; it is never appended to.
 *
 * @param requestId the action id the status messages will reference
 * @param entries the notes, zero to sixteen; copied so the caller cannot change them later
 * @param pending the texts of his unfinished goals, zero to five; the last page of the book
 * @param timeoutMs how long the mod may take before giving up
 */
public record DeliverBlackBookAction(String requestId, List<BookEntry> entries, List<String> pending, int timeoutMs)
        implements BridgeMessage {

    /** Null checks, then copies of the notes and goals. The schema bounds the counts and the text. */
    public DeliverBlackBookAction {
        Objects.requireNonNull(requestId, "request_id");
        entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
        pending = List.copyOf(Objects.requireNonNull(pending, "pending"));
    }
}
