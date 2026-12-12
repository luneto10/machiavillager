package io.github.luneto10.machiavillager.domain.meeting;

import java.util.Objects;
import java.util.Optional;

/**
 * The one reply the backend may send for the meeting that waits for it. Pure: no Minecraft types. Server thread
 * only, like the meeting that uses it. Holds a single slot, because only one meeting runs at a time.
 */
public final class MeetingReplies {

    /** A reply the backend chose: how it read the answer and the line he says next. */
    public record Reply(MeetingAnswer answer, String line) {}

    // The meeting that expects a reply; null when none is awaited.
    private String expectedId;
    // The reply that arrived for the expected meeting, or null while it is still awaited.
    private Reply reply;

    /** Starts waiting for a reply to this meeting. Forgets any earlier wait. */
    public void expect(String meetingId) {
        expectedId = Objects.requireNonNull(meetingId, "meetingId");
        reply = null;
    }

    /**
     * Stores the reply when it answers the awaited meeting, the line passes the same checks as a talk line, and no
     * reply is stored yet. Returns whether it was stored.
     */
    public boolean accept(String meetingId, MeetingAnswer answer, String line) {
        if (expectedId == null || !expectedId.equals(meetingId) || reply != null) {
            return false;
        }
        if (!MeetingScripts.validLine(line)) {
            return false;
        }
        reply = new Reply(answer, line);
        return true;
    }

    /** The stored reply for this meeting, removed so it is used at most once. Empty when there is none. */
    public Optional<Reply> take(String meetingId) {
        if (expectedId == null || !expectedId.equals(meetingId) || reply == null) {
            return Optional.empty();
        }
        Reply taken = reply;
        expectedId = null;
        reply = null;
        return Optional.of(taken);
    }

    /** Stops waiting for this meeting, so a late reply for it is refused. */
    public void cancel(String meetingId) {
        if (meetingId.equals(expectedId)) {
            expectedId = null;
            reply = null;
        }
    }
}
