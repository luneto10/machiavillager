package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.lines.LineKind;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.List;
import java.util.Objects;

/**
 * Backend sends lines for one kind of moment, such as a hint. The lines may hold placeholders like {player}; the
 * mod does not fill them here.
 *
 * @param requestId the action id the status messages will reference
 * @param kind the line kind, such as bark or hurt
 * @param phase the story phase
 * @param mood his mood
 * @param band the affinity band on the wire, or null when absent
 * @param situation the world situation on the wire, or null when absent (the plain pool)
 * @param lines the lines, one to thirty; copied so the caller cannot change them later
 * @param timeoutMs how long the mod may take before giving up
 */
public record DeliverLinesAction(
        String requestId,
        LineKind kind,
        Phase phase,
        Mood mood,
        String band,
        String situation,
        List<String> lines,
        int timeoutMs) implements BridgeMessage {

    /** Null checks, then a copy of the lines. The schema bounds the line count and the text. */
    public DeliverLinesAction {
        Objects.requireNonNull(requestId, "request_id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(mood, "mood");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
    }
}
