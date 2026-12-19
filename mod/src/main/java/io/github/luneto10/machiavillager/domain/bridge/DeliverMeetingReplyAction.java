package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;
import java.util.Objects;

/**
 * Backend sends the one line he says after the player's answer, which replaces the closing line.
 *
 * @param requestId the action id the status messages will reference
 * @param meetingId the meeting this reply is for, echoed from the meeting_reply event
 * @param answer how the backend read the player's answer
 * @param line his reaction and farewell, one spoken line
 * @param end true when he is done with an open talk, so the floor does not reopen
 * @param timeoutMs how long the mod may take before giving up
 */
public record DeliverMeetingReplyAction(
        String requestId, String meetingId, MeetingAnswer answer, String line, boolean end, int timeoutMs)
        implements BridgeMessage {

    /** Null checks only; the line and the answer are checked where the reply is stored. */
    public DeliverMeetingReplyAction {
        Objects.requireNonNull(requestId, "request_id");
        Objects.requireNonNull(meetingId, "meeting_id");
        Objects.requireNonNull(answer, "answer");
        Objects.requireNonNull(line, "line");
    }
}
