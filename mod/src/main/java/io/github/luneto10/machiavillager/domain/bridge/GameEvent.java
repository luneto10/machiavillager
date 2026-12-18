package io.github.luneto10.machiavillager.domain.bridge;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * The mod reports a short game event, such as a player hitting him. No reply is expected from the mod's side.
 *
 * @param eventId the event id, prefixed evt_
 * @param occurredAt when the event happened, in UTC
 * @param playerUuid the player's UUID
 * @param playerName the player's name
 * @param kind what happened
 * @param debt the debt facts, for the debt kinds only; null otherwise
 */
public record GameEvent(
        String eventId, Instant occurredAt, UUID playerUuid, String playerName, GameEventKind kind, DebtFacts debt)
        implements BridgeMessage {

    /** Null checks only; the limits are enforced by the schema. */
    public GameEvent {
        Objects.requireNonNull(eventId, "event_id");
        Objects.requireNonNull(occurredAt, "occurred_at");
        Objects.requireNonNull(playerUuid, "player_uuid");
        Objects.requireNonNull(playerName, "player_name");
        Objects.requireNonNull(kind, "kind");
    }

    /** A game event that is not about a debt. */
    public GameEvent(String eventId, Instant occurredAt, UUID playerUuid, String playerName, GameEventKind kind) {
        this(eventId, occurredAt, playerUuid, playerName, kind, null);
    }
}
