package io.github.luneto10.machiavillager.domain.bridge;

import java.util.List;
import java.util.Objects;

/**
 * Backend sends a Gazette edition. It replaces the edition the village reads.
 *
 * @param requestId the action id the status messages will reference
 * @param day the Minecraft day the edition is about
 * @param edition the edition number, from 1
 * @param sections one to four sections in reading order; copied so the caller cannot change them later
 * @param timeoutMs how long the mod may take before giving up
 */
public record DeliverGazetteAction(
        String requestId, int day, int edition, List<GazetteSection> sections, int timeoutMs) implements BridgeMessage {

    /** Null checks, then a copy of the sections. The schema bounds the numbers and the count. */
    public DeliverGazetteAction {
        Objects.requireNonNull(requestId, "request_id");
        sections = List.copyOf(Objects.requireNonNull(sections, "sections"));
    }
}
