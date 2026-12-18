package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * The mod reports that a player spoke. No reply is expected from the mod's side.
 *
 * @param eventId the event id, prefixed evt_
 * @param occurredAt when the chat happened, in UTC
 * @param playerUuid the speaker's UUID
 * @param playerName the speaker's name
 * @param text what was said
 * @param addressed why the mod forwarded the line
 * @param conversationId optional conversation this message belongs to
 * @param npc his state when the player spoke, when the mod sends it
 * @param stance where the player stands on his plan, when the mod knows it
 * @param scheme the scheme of his plan, when there is a plan
 * @param stanceMinutesAgo whole minutes since his last clear answer, when the stance is sent and he answered
 * @param ledger what he has counted about the player, when he has a ledger of them
 */
public record PlayerChatEvent(
        String eventId,
        Instant occurredAt,
        UUID playerUuid,
        String playerName,
        String text,
        Addressed addressed,
        Optional<String> conversationId,
        Optional<NpcSnapshot> npc,
        Optional<Stance> stance,
        Optional<Scheme> scheme,
        Optional<Integer> stanceMinutesAgo,
        Optional<LedgerFacts> ledger) implements BridgeMessage {

    /** Null checks only; the limits are enforced by the schema. */
    public PlayerChatEvent {
        Objects.requireNonNull(eventId, "event_id");
        Objects.requireNonNull(occurredAt, "occurred_at");
        Objects.requireNonNull(playerUuid, "player_uuid");
        Objects.requireNonNull(playerName, "player_name");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(addressed, "addressed");
        Objects.requireNonNull(conversationId, "conversation_id");
        Objects.requireNonNull(npc, "npc");
        Objects.requireNonNull(stance, "stance");
        Objects.requireNonNull(scheme, "scheme");
        Objects.requireNonNull(stanceMinutesAgo, "stance_minutes_ago");
        Objects.requireNonNull(ledger, "ledger");
    }

    /** A chat line without a ledger: the ledger is sent only when he has one of the player. */
    public PlayerChatEvent(
            String eventId,
            Instant occurredAt,
            UUID playerUuid,
            String playerName,
            String text,
            Addressed addressed,
            Optional<String> conversationId,
            Optional<NpcSnapshot> npc,
            Optional<Stance> stance,
            Optional<Scheme> scheme,
            Optional<Integer> stanceMinutesAgo) {
        this(eventId, occurredAt, playerUuid, playerName, text, addressed, conversationId, npc, stance, scheme,
                stanceMinutesAgo, Optional.empty());
    }
}
