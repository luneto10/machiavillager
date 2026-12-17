package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.lines.LineKind;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.time.Instant;
import java.util.Objects;

/**
 * The mod asks for lines of one kind at the current phase and mood. The backend may answer with a deliver_lines
 * action; no reply is required here.
 *
 * @param eventId the event id, prefixed evt_
 * @param occurredAt when the mod asked, in UTC
 * @param kind the line kind, such as bark or hurt
 * @param phase the story phase
 * @param mood his mood
 * @param band the affinity band on the wire, or null when the kind has none (bark, hint, mutter)
 * @param situation the world situation on the wire, or null when there is none (every kind but mutter, or NONE)
 */
public record LinesNeededEvent(
        String eventId, Instant occurredAt, LineKind kind, Phase phase, Mood mood, String band, String situation)
        implements BridgeMessage {

    /** Null checks only: the schema holds the allowed spellings. */
    public LinesNeededEvent {
        Objects.requireNonNull(eventId, "event_id");
        Objects.requireNonNull(occurredAt, "occurred_at");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(mood, "mood");
    }
}
