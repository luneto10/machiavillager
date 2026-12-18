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
 * @param count how many things he saw, for the witnessed kinds only, at least 1; null otherwise
 */
public record GameEvent(
        String eventId,
        Instant occurredAt,
        UUID playerUuid,
        String playerName,
        GameEventKind kind,
        DebtFacts debt,
        Integer count)
        implements BridgeMessage {

    /** Null checks, and the count only where the kind is witnessed. The schema bounds the rest. */
    public GameEvent {
        Objects.requireNonNull(eventId, "event_id");
        Objects.requireNonNull(occurredAt, "occurred_at");
        Objects.requireNonNull(playerUuid, "player_uuid");
        Objects.requireNonNull(playerName, "player_name");
        Objects.requireNonNull(kind, "kind");
        if (kind.witnessed() != (count != null) || (count != null && count < 1)) {
            throw new IllegalArgumentException("count is required, and at least 1, for witnessed kinds only");
        }
    }

    /** A game event that is not about a debt. */
    public GameEvent(String eventId, Instant occurredAt, UUID playerUuid, String playerName, GameEventKind kind) {
        this(eventId, occurredAt, playerUuid, playerName, kind, null, null);
    }

    /** A game event about a debt. */
    public GameEvent(
            String eventId, Instant occurredAt, UUID playerUuid, String playerName, GameEventKind kind, DebtFacts debt) {
        this(eventId, occurredAt, playerUuid, playerName, kind, debt, null);
    }
}
