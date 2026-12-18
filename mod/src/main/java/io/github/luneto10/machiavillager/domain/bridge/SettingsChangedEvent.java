package io.github.luneto10.machiavillager.domain.bridge;

import java.time.Instant;
import java.util.Objects;

/**
 * The mod tells the backend the player saved new settings. Both values are always sent, so the backend never has to
 * guess which one changed.
 *
 * @param eventId the event id, prefixed evt_
 * @param occurredAt when the settings were saved, in UTC
 * @param language the language tag, such as en or pt-BR
 * @param profanity the profanity level: off, mild or full
 */
public record SettingsChangedEvent(String eventId, Instant occurredAt, String language, String profanity)
        implements BridgeMessage {

    /** Null checks only; the values are checked by the schema. */
    public SettingsChangedEvent {
        Objects.requireNonNull(eventId, "event_id");
        Objects.requireNonNull(occurredAt, "occurred_at");
        Objects.requireNonNull(language, "language");
        Objects.requireNonNull(profanity, "profanity");
    }
}
