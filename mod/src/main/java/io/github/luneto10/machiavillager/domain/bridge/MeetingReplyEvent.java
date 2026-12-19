package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * The player answered the closing question of a summoned meeting. The backend answers with a deliver_meeting_reply
 * action.
 *
 * @param eventId the event id, prefixed evt_
 * @param occurredAt when the mod saw the answer, in UTC
 * @param meetingId the meeting the question belongs to, echoed back by the backend
 * @param playerName the summoned player's name
 * @param phase the story phase
 * @param mood his mood
 * @param affinity how much he likes the player, 0 to 100
 * @param independence how far he has broken away, 0 to 100
 * @param stance where the player stands on his plan before this answer
 * @param text what the player typed, 1 to 256 characters
 * @param talk the lines he spoke before the question, in order, 1 to 7 lines
 * @param scheme the scheme of his plan when known, null otherwise
 * @param playerUuid the player's id, so the talk joins the chat thread; null when not known
 * @param open true when the player spoke in the open floor, not to the closing question
 */
public record MeetingReplyEvent(
        String eventId,
        Instant occurredAt,
        String meetingId,
        String playerName,
        Phase phase,
        Mood mood,
        int affinity,
        int independence,
        Stance stance,
        String text,
        List<String> talk,
        Scheme scheme,
        boolean open,
        String playerUuid) implements BridgeMessage {

    /** A reply that names no player id, the same as before talks were kept with the chat. */
    public MeetingReplyEvent(
            String eventId,
            Instant occurredAt,
            String meetingId,
            String playerName,
            Phase phase,
            Mood mood,
            int affinity,
            int independence,
            Stance stance,
            String text,
            List<String> talk,
            Scheme scheme,
            boolean open) {
        this(eventId, occurredAt, meetingId, playerName, phase, mood, affinity, independence, stance, text, talk,
                scheme, open, null);
    }

    /** A reply to the closing question, the same as before the open floor existed. */
    public MeetingReplyEvent(
            String eventId,
            Instant occurredAt,
            String meetingId,
            String playerName,
            Phase phase,
            Mood mood,
            int affinity,
            int independence,
            Stance stance,
            String text,
            List<String> talk,
            Scheme scheme) {
        this(eventId, occurredAt, meetingId, playerName, phase, mood, affinity, independence, stance, text, talk,
                scheme, false, null);
    }

    /** Null checks and a copy of the talk. The schema bounds the text and numbers. */
    public MeetingReplyEvent {
        Objects.requireNonNull(eventId, "event_id");
        Objects.requireNonNull(occurredAt, "occurred_at");
        Objects.requireNonNull(meetingId, "meeting_id");
        Objects.requireNonNull(playerName, "player_name");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(mood, "mood");
        Objects.requireNonNull(stance, "stance");
        Objects.requireNonNull(text, "text");
        talk = List.copyOf(Objects.requireNonNull(talk, "talk"));
    }
}
