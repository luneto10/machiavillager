package io.github.luneto10.machiavillager.domain.bridge;

import java.util.Objects;

/**
 * One section of a Gazette edition.
 *
 * @param kind which part of the paper it is; the mod writes the heading
 * @param text the section, one to 450 characters
 */
public record GazetteSection(Kind kind, String text) {

    /** The parts of the paper, in the wire's lowercase names. */
    public enum Kind { FRONT, PALACE, SOURCE, WANTED }

    /** Null checks only. The schema bounds the length. */
    public GazetteSection {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(text, "text");
    }
}
