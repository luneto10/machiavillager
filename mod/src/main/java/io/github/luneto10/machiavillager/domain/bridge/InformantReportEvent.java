package io.github.luneto10.machiavillager.domain.bridge;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The mod tells the backend what the informant heard a player say, once he got away with it.
 *
 * @param eventId the event id, prefixed evt_
 * @param occurredAt when he left, in UTC
 * @param playerUuid the overheard player
 * @param playerName the overheard player's name
 * @param lines the public chat lines he heard, oldest first
 */
public record InformantReportEvent(
        String eventId, Instant occurredAt, UUID playerUuid, String playerName, List<String> lines)
        implements BridgeMessage {

    /** Null checks and an immutable copy; the limits are enforced by the schema. */
    public InformantReportEvent {
        Objects.requireNonNull(eventId, "event_id");
        Objects.requireNonNull(occurredAt, "occurred_at");
        Objects.requireNonNull(playerUuid, "player_uuid");
        Objects.requireNonNull(playerName, "player_name");
        lines = List.copyOf(lines);
    }
}
