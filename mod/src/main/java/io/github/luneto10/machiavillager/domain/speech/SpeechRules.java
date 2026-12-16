package io.github.luneto10.machiavillager.domain.speech;

import io.github.luneto10.machiavillager.domain.EnvSettings;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;

/** Rules that limit how often he speaks. Pure Java: no Minecraft imports. */
public final class SpeechRules {
    /** Environment variable that overrides the unprompted cooldown, in whole seconds. */
    public static final String COOLDOWN_VARIABLE = "MACHIAVILLAGER_SPEECH_COOLDOWN_SECONDS";

    /** Default wait between unprompted speeches: 3 minutes (ADR 0004, decision 9). */
    public static final Duration UNPROMPTED_COOLDOWN_DEFAULT = Duration.ofSeconds(180);

    /** Game ticks per second, the unit the cooldown is counted in. */
    public static final long TICKS_PER_SECOND = 20;

    private SpeechRules() {}

    /**
     * The minimum wait between unprompted speeches. A reply to a player is not unprompted: the executor lets it
     * through and never counts it; every other speak counts, private ones included. Invalid or missing values fall
     * back to the default; zero means no limit.
     */
    public static Duration unpromptedCooldown(Map<String, String> env) {
        return EnvSettings.seconds(env, COOLDOWN_VARIABLE, UNPROMPTED_COOLDOWN_DEFAULT);
    }

    /** Converts a wait to game ticks. Zero means no limit, so the result is zero. */
    public static long toTicks(Duration wait) {
        Objects.requireNonNull(wait, "wait");
        return wait.toSeconds() * TICKS_PER_SECOND;
    }
}
