package io.github.luneto10.machiavillager.domain.language;

import java.util.Optional;

/** How much the NPC swears. The wire value is the lowercase name. */
public enum Profanity {
    OFF,
    MILD,
    FULL;

    public String wire() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The level with this wire value, or MILD when the value is unknown. */
    public static Profanity fromWire(String wire) {
        return parseWire(wire).orElse(MILD);
    }

    /** The level with this wire value, empty when the value is unknown. The command uses it to reject bad input. */
    public static Optional<Profanity> parseWire(String wire) {
        for (Profanity level : values()) {
            if (level.wire().equals(wire)) {
                return Optional.of(level);
            }
        }
        return Optional.empty();
    }
}
