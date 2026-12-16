package io.github.luneto10.machiavillager.domain;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Reads settings from an environment map. The caller passes the map (usually {@code System.getenv()}), so this stays
 * pure and testable. Pure Java: no Minecraft imports.
 */
public final class EnvSettings {
    // Digits only, at most nine: a non-negative integer that cannot overflow a long when converted to ticks.
    private static final Pattern WHOLE_SECONDS = Pattern.compile("[0-9]{1,9}");

    private EnvSettings() {}

    /**
     * A whole number of seconds, 0 included. A missing or unreadable value falls back to {@code fallback}, because a
     * bad setting must never stop the server.
     */
    public static Duration seconds(Map<String, String> env, String variable, Duration fallback) {
        Objects.requireNonNull(env, "env");
        Objects.requireNonNull(variable, "variable");
        Objects.requireNonNull(fallback, "fallback");
        String raw = env.get(variable);
        // Missing or unreadable settings fall back quietly.
        if (raw == null || !WHOLE_SECONDS.matcher(raw.strip()).matches()) {
            return fallback;
        }
        return Duration.ofSeconds(Long.parseLong(raw.strip()));
    }
}
