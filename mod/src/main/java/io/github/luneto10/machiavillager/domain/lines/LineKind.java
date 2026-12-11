package io.github.luneto10.machiavillager.domain.lines;

import java.util.Locale;
import java.util.Optional;

/**
 * The kinds of spoken line. Bark, hint and mutter are the old ones: an idle bark, a hint about a village, and a
 * mutter to himself. Hurt and teleport are his reactions to a player; the meeting kinds are said in a summoned
 * meeting. The reactions and the meeting kinds are keyed by an affinity band, see {@link #usesBand()}.
 */
public enum LineKind {
    BARK,
    HINT,
    MUTTER,
    HURT,
    TELEPORT,
    MEETING_OPENING,
    MEETING_STATUS,
    MEETING_VILLAGE,
    MEETING_BOND,
    MEETING_INDEPENDENCE,
    MEETING_CLOSING;

    /** The lowercase name used on the wire and in saved ids, such as "bark" or "meeting_opening". */
    public String wire() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** True for the kinds whose pools are keyed by an affinity band: every kind except bark, hint and mutter. */
    public boolean usesBand() {
        return switch (this) {
            case BARK, HINT, MUTTER -> false;
            default -> true;
        };
    }

    /** The kind whose wire name matches exactly, or empty for an unknown or missing name. */
    public static Optional<LineKind> fromWire(String wire) {
        // A missing name is unknown, not an error: the backend may send anything.
        if (wire == null) {
            return Optional.empty();
        }

        for (LineKind kind : values()) {
            if (kind.wire().equals(wire)) {
                return Optional.of(kind);
            }
        }
        return Optional.empty();
    }
}
