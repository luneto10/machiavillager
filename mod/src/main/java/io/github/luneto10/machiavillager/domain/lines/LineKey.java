package io.github.luneto10.machiavillager.domain.lines;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * The key of one pool of lines: which kind of line, in which story phase, in which mood, and for the kinds that
 * use it, in which affinity band. Its id form, such as "hint:seeds:bored" or "hurt:seeds:calm:despised", is the
 * name a saved pool is stored under. A key with no band (NONE) keeps the old three-part id.
 */
public record LineKey(LineKind kind, Phase phase, Mood mood, AffinityBand band) {

    private static final String SEPARATOR = ":";
    private static final int PARTS = 3;
    private static final int BANDED_PARTS = 4;

    /** Kind, phase, mood and band are all required; a band of NONE means the key has none. */
    public LineKey {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(mood, "mood");
        Objects.requireNonNull(band, "band");
    }

    /** The saved form: kind, phase and mood in lowercase, then the band when there is one, joined by colons. */
    public String id() {
        String base = kind.wire() + SEPARATOR + lower(phase.name()) + SEPARATOR + lower(mood.name());
        return band == AffinityBand.NONE ? base : base + SEPARATOR + band.wire().orElseThrow();
    }

    /**
     * The key whose id matches, or empty when any part is unknown or the shape is wrong. A three-part id has no
     * band; a four-part id must end in a known band.
     */
    public static Optional<LineKey> fromId(String id) {
        if (id == null) {
            return Optional.empty();
        }

        // A limit of -1 keeps trailing empty parts, so "hint:seeds:" is refused instead of silently accepted.
        String[] parts = id.split(SEPARATOR, -1);
        if (parts.length != PARTS && parts.length != BANDED_PARTS) {
            return Optional.empty();
        }

        Optional<LineKind> kind = LineKind.fromWire(parts[0]);
        Optional<Phase> phase = byLowerName(Phase.values(), parts[1]);
        Optional<Mood> mood = byLowerName(Mood.values(), parts[2]);
        // Only a four-part id names a band; a three-part id is the key without one.
        Optional<AffinityBand> band = parts.length == BANDED_PARTS
                ? AffinityBand.fromWire(parts[3])
                : Optional.of(AffinityBand.NONE);
        if (kind.isEmpty() || phase.isEmpty() || mood.isEmpty() || band.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new LineKey(kind.get(), phase.get(), mood.get(), band.get()));
    }

    private static <E extends Enum<E>> Optional<E> byLowerName(E[] constants, String wanted) {
        return Arrays.stream(constants)
                .filter(constant -> lower(constant.name()).equals(wanted))
                .findFirst();
    }

    private static String lower(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
