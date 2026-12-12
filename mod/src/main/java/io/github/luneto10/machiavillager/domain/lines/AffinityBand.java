package io.github.luneto10.machiavillager.domain.lines;

import java.util.Locale;
import java.util.Optional;

/**
 * How he feels about one player, as a band of the affinity score. The banded line kinds keep one pool per band.
 * NONE is for the kinds without a band, such as bark, hint and mutter: it has no wire name.
 */
public enum AffinityBand {
    NONE,
    DESPISED,
    DISTRUSTED,
    NEUTRAL,
    LIKED,
    ADORED;

    // Upper edges of the bands, inclusive, from the lowest band up: the same edges as the backend.
    private static final int DESPISED_MAX = 19;
    private static final int DISTRUSTED_MAX = 39;
    private static final int NEUTRAL_MAX = 59;
    private static final int LIKED_MAX = 79;

    /** The band of an affinity score: 0 to 100 in practice; anything at or below 19 is despised. */
    public static AffinityBand of(int affinity) {
        if (affinity <= DESPISED_MAX) {
            return DESPISED;
        }
        if (affinity <= DISTRUSTED_MAX) {
            return DISTRUSTED;
        }
        if (affinity <= NEUTRAL_MAX) {
            return NEUTRAL;
        }
        if (affinity <= LIKED_MAX) {
            return LIKED;
        }
        return ADORED;
    }

    /** The lowercase name used on the wire and in saved ids, such as "despised". Empty for NONE. */
    public Optional<String> wire() {
        // NONE is not a band the backend knows, so it is never sent.
        if (this == NONE) {
            return Optional.empty();
        }
        return Optional.of(name().toLowerCase(Locale.ROOT));
    }

    /** The band whose wire name matches exactly, or empty for an unknown or missing name. */
    public static Optional<AffinityBand> fromWire(String wire) {
        // A missing name is unknown, not an error: the caller decides what that means.
        if (wire == null) {
            return Optional.empty();
        }

        for (AffinityBand band : values()) {
            if (band.wire().filter(wire::equals).isPresent()) {
                return Optional.of(band);
            }
        }
        return Optional.empty();
    }
}
