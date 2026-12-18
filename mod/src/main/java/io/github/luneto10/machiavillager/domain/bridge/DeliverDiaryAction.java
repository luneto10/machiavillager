package io.github.luneto10.machiavillager.domain.bridge;

import java.util.List;
import java.util.Objects;

/**
 * Backend sends his whole diary. The list replaces every entry he keeps; it is never appended to.
 *
 * @param requestId the action id the status messages will reference
 * @param entries the diary, zero to sixty, one entry per day; copied so the caller cannot change them later
 * @param timeoutMs how long the mod may take before giving up
 */
public record DeliverDiaryAction(String requestId, List<DiaryEntry> entries, int timeoutMs) implements BridgeMessage {

    /** Null checks, then a copy of the entries. The schema bounds the count, the days and the text. */
    public DeliverDiaryAction {
        Objects.requireNonNull(requestId, "request_id");
        entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
    }
}
