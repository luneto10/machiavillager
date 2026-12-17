package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import java.util.List;
import java.util.Objects;

/**
 * Backend asks what he can see: between one and three things to look at, answered together in the succeeded
 * status. The schema holds the limits, so the record only checks for null.
 *
 * @param requestId the action id the status messages will reference
 * @param queries what to look at, in order
 * @param timeoutMs how long the mod may take before giving up
 */
public record QueryAction(String requestId, List<QueryItem> queries, int timeoutMs) implements BridgeMessage {

    /** Null checks only: the schema checks the id, the item count and the timeout. */
    public QueryAction {
        Objects.requireNonNull(requestId, "request_id");
        queries = List.copyOf(Objects.requireNonNull(queries, "queries"));
    }
}
