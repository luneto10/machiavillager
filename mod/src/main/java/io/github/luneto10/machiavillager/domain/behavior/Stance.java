package io.github.luneto10.machiavillager.domain.behavior;

import java.util.Locale;
import java.util.Optional;

/** Where a player stands on his plan. Wire names are the lowercase constant names: undecided, ally, dissident. */
public enum Stance {
    /** Has not taken a side yet. */
    UNDECIDED,
    /** Backs his plan. */
    ALLY,
    /** Opposes his plan. */
    DISSIDENT;

    /** The spelling on the wire and in the saved data. */
    public String wireName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The stance with this wire name, or empty when there is none. */
    public static Optional<Stance> fromWire(String wire) {
        for (Stance stance : values()) {
            if (stance.wireName().equals(wire)) {
                return Optional.of(stance);
            }
        }
        return Optional.empty();
    }
}
