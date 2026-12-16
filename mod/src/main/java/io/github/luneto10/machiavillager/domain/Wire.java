package io.github.luneto10.machiavillager.domain;

import java.util.Locale;
import java.util.Optional;

/**
 * The wire spelling of an enum: its constant name in lowercase, such as {@code butt_in}. One place for the rule, so
 * no enum writes its own copy. Pure Java: no Minecraft imports.
 */
public final class Wire {

    private Wire() {}

    /** The lowercase constant name, the spelling used on the wire and in the saved data. */
    public static String name(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    /** The constant whose wire name matches exactly, or empty for an unknown or missing name. */
    public static <E extends Enum<E>> Optional<E> parse(Class<E> type, String wire) {
        // A missing name is unknown, not an error: the caller decides what that means.
        if (wire == null) {
            return Optional.empty();
        }

        for (E constant : type.getEnumConstants()) {
            if (name(constant).equals(wire)) {
                return Optional.of(constant);
            }
        }
        return Optional.empty();
    }
}
