package io.github.luneto10.machiavillager.domain.story;

import java.util.Locale;
import java.util.Optional;

/**
 * The scheme behind his plan. The brand is always the Emerald Empire; the backend words each role. Wire names are
 * the lowercase constant names: legion, emerald_bank, the_order.
 */
public enum Scheme {
    /** The general's plan. */
    LEGION,
    /** The treasurer's plan. */
    EMERALD_BANK,
    /** The prophet's plan. */
    THE_ORDER;

    /** The spelling on the wire and in the saved data. */
    public String wireName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The scheme with this wire name, or empty when there is none. */
    public static Optional<Scheme> fromWire(String wire) {
        for (Scheme scheme : values()) {
            if (scheme.wireName().equals(wire)) {
                return Optional.of(scheme);
            }
        }
        return Optional.empty();
    }
}
