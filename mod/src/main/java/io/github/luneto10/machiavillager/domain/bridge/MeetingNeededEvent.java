package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.meeting.Topic;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * The mod summoned a player and asks the backend to write the whole talk. The backend answers with a
 * deliver_meeting action; no reply is required here.
 *
 * @param eventId the event id, prefixed evt_
 * @param occurredAt when the mod asked, in UTC
 * @param meetingId the id the mod chose; the backend echoes it back
 * @param playerName the summoned player's name
 * @param phase the story phase on the wire
 * @param mood the mood on the wire
 * @param affinity how much he likes the player, 0 to 100
 * @param independence how far he has broken away, 0 to 100
 * @param topics the parts of the talk, in order: 2 to 6, starts with opening, ends with closing, no repeats
 * @param village the village he points out, required exactly when the topics name it; null otherwise
 */
public record MeetingNeededEvent(
        String eventId,
        Instant occurredAt,
        String meetingId,
        String playerName,
        String phase,
        String mood,
        int affinity,
        int independence,
        List<Topic> topics,
        MeetingVillage village) implements BridgeMessage {

    private static final int MIN_TOPICS = 2;
    private static final int MAX_TOPICS = 6;

    /** Null checks, a copy of the topics, then the topic and village rules. The schema bounds the text and numbers. */
    public MeetingNeededEvent {
        Objects.requireNonNull(eventId, "event_id");
        Objects.requireNonNull(occurredAt, "occurred_at");
        Objects.requireNonNull(meetingId, "meeting_id");
        Objects.requireNonNull(playerName, "player_name");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(mood, "mood");
        topics = List.copyOf(Objects.requireNonNull(topics, "topics"));
        // The talk needs a few parts, and the wire refuses anything else, so the mod must not send it.
        if (topics.size() < MIN_TOPICS || topics.size() > MAX_TOPICS) {
            throw new IllegalArgumentException("topics must hold 2 to 6 parts");
        }
        // A talk always opens with a greeting and closes the meeting, so both ends are fixed.
        if (topics.get(0) != Topic.OPENING || topics.get(topics.size() - 1) != Topic.CLOSING) {
            throw new IllegalArgumentException("topics must start with opening and end with closing");
        }
        // A part is spoken once, so a repeat would make the talk say it twice.
        if (topics.stream().distinct().count() != topics.size()) {
            throw new IllegalArgumentException("topics must not repeat");
        }
        // The village is named only when the talk names it, and then it has to be given.
        if (topics.contains(Topic.VILLAGE) != (village != null)) {
            throw new IllegalArgumentException("village must be set exactly when topics include village");
        }
    }
}
