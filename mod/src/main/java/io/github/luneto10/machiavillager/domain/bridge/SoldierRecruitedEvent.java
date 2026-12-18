package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.army.Rank;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * The mod tells the backend a nameless villager just became a soldier, so the backend can invent its name.
 *
 * @param eventId the event id, prefixed evt_
 * @param occurredAt when the villager was recruited, in UTC
 * @param soldier the new soldier
 * @param rank the rank it got
 */
public record SoldierRecruitedEvent(String eventId, Instant occurredAt, UUID soldier, Rank rank)
        implements BridgeMessage {

    /** Null checks only. */
    public SoldierRecruitedEvent {
        Objects.requireNonNull(eventId, "event_id");
        Objects.requireNonNull(occurredAt, "occurred_at");
        Objects.requireNonNull(soldier, "soldier_uuid");
        Objects.requireNonNull(rank, "rank");
    }
}
