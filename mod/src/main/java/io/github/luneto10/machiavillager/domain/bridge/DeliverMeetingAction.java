package io.github.luneto10.machiavillager.domain.bridge;

import java.util.List;
import java.util.Objects;

/**
 * Backend sends the whole talk of one meeting, one line per topic. The mod checks it against the meeting it
 * asked for before it keeps it.
 *
 * @param requestId the action id the status messages will reference
 * @param meetingId the meeting this talk is for, echoed from the meeting_needed event
 * @param lines the talk, one line per topic in the same order; copied so the caller cannot change them later
 * @param timeoutMs how long the mod may take before giving up
 */
public record DeliverMeetingAction(String requestId, String meetingId, List<String> lines, int timeoutMs)
        implements BridgeMessage {

    /** Null checks, then a copy of the lines. The count and the text are checked where the talk is stored. */
    public DeliverMeetingAction {
        Objects.requireNonNull(requestId, "request_id");
        Objects.requireNonNull(meetingId, "meeting_id");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
    }
}
