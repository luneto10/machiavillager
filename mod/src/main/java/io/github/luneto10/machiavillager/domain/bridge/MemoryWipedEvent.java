package io.github.luneto10.machiavillager.domain.bridge;

import java.time.Instant;
import java.util.Objects;

/**
 * The mod tells the backend the operator erased his memory of this world. It carries no data: the backend clears
 * what it keeps for the world.
 *
 * @param eventId the event id, prefixed evt_
 * @param occurredAt when the memory was erased, in UTC
 */
public record MemoryWipedEvent(String eventId, Instant occurredAt) implements BridgeMessage {

    /** Null checks only. */
    public MemoryWipedEvent {
        Objects.requireNonNull(eventId, "event_id");
        Objects.requireNonNull(occurredAt, "occurred_at");
    }
}
