package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.EnvSettings;
import io.github.luneto10.machiavillager.domain.speech.SpeechRules;
import io.github.luneto10.machiavillager.domain.time.PerPlayerCooldown;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Limits how often each player's overheard lines reach the backend, so a chatty player cannot burn the token
 * budget. Lines that name him are never limited and never reach this class. Pure Java: no Minecraft imports.
 */
public final class NearChatCooldown {
    /** Environment variable for the wait between forwarded overheard lines per player, in whole seconds. */
    public static final String COOLDOWN_VARIABLE = "MACHIAVILLAGER_NEAR_COOLDOWN_SECONDS";

    /** Default wait between overheard lines from one player: 5 seconds. */
    public static final Duration COOLDOWN_DEFAULT = Duration.ofSeconds(5);

    // A zero wait is a PerPlayerCooldown that is always ready, so "no limit" needs no special case here.
    private final PerPlayerCooldown cooldowns;

    /** A limit of {@code cooldownTicks} per player. Zero means no limit. */
    public NearChatCooldown(long cooldownTicks) {
        this.cooldowns = new PerPlayerCooldown(cooldownTicks);
    }

    /**
     * Forwards one overheard line from this player if they have no recorded line or the wait has passed.
     * Returns true when it was allowed, and then records this tick; a refused line leaves the record alone.
     */
    public boolean tryAcquire(UUID player, long gameTick) {
        Objects.requireNonNull(player, "player");
        return cooldowns.tryUse(player, gameTick);
    }

    /**
     * The per-player wait in game ticks. Missing or invalid values fall back to the default; zero means no limit.
     */
    public static long cooldownTicks(Map<String, String> env) {
        return SpeechRules.toTicks(EnvSettings.seconds(env, COOLDOWN_VARIABLE, COOLDOWN_DEFAULT));
    }
}
