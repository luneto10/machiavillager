package io.github.luneto10.machiavillager.domain.lines;

import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.Objects;
import java.util.Optional;

/**
 * The key of one pool of lines: which kind of line, in which story phase, in which mood, and for the kinds that
 * use them, in which affinity band and in which world situation. Its id form, such as "hint:seeds:bored",
 * "hurt:seeds:calm:despised" or "mutter:seeds:calm:rain", is the name a saved pool is stored under. A part the kind
 * does not use is NONE and is left out of the id.
 */
public record LineKey(LineKind kind, Phase phase, Mood mood, AffinityBand band, LineSituation situation) {

    private static final String SEPARATOR = ":";
    private static final int PARTS = 3;
    private static final int OPTIONAL_PART = PARTS;

    /** Kind, phase, mood, band and situation are all required; NONE in band or situation means the key has none. */
    public LineKey {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(mood, "mood");
        Objects.requireNonNull(band, "band");
        Objects.requireNonNull(situation, "situation");
    }

    /**
     * The saved form: kind, phase and mood in lowercase, then the band and then the situation when there are any,
     * joined by colons.
     */
    public String id() {
        String base = Wire.name(kind) + SEPARATOR + Wire.name(phase) + SEPARATOR + Wire.name(mood);
        String withBand = band == AffinityBand.NONE ? base : base + SEPARATOR + band.wire().orElseThrow();
        return situation == LineSituation.NONE ? withBand : withBand + SEPARATOR + situation.wire().orElseThrow();
    }

    /**
     * The key whose id matches, or empty when any part is unknown or the shape is wrong. A three-part id has no
     * band and no situation; a four-part id ends in a known band or a known situation, never both, since no name is
     * both. Five or more parts are refused. Whether the kind uses the band or the situation is not checked here.
     */
    public static Optional<LineKey> fromId(String id) {
        if (id == null) {
            return Optional.empty();
        }

        // A limit of -1 keeps trailing empty parts, so "hint:seeds:" is refused instead of silently accepted.
        String[] parts = id.split(SEPARATOR, -1);
        if (parts.length != PARTS && parts.length != PARTS + 1) {
            return Optional.empty();
        }

        Optional<LineKind> kind = Wire.parse(LineKind.class, parts[0]);
        Optional<Phase> phase = Wire.parse(Phase.class, parts[1]);
        Optional<Mood> mood = Wire.parse(Mood.class, parts[2]);
        if (kind.isEmpty() || phase.isEmpty() || mood.isEmpty()) {
            return Optional.empty();
        }
        if (parts.length == PARTS) {
            return Optional.of(new LineKey(kind.get(), phase.get(), mood.get(), AffinityBand.NONE, LineSituation.NONE));
        }

        Optional<AffinityBand> band = AffinityBand.fromWire(parts[OPTIONAL_PART]);
        if (band.isPresent()) {
            return Optional.of(new LineKey(kind.get(), phase.get(), mood.get(), band.get(), LineSituation.NONE));
        }
        return LineSituation.fromWire(parts[OPTIONAL_PART])
                .map(situation -> new LineKey(kind.get(), phase.get(), mood.get(), AffinityBand.NONE, situation));
    }
}
