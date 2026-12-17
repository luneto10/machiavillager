package io.github.luneto10.machiavillager.domain.language;

import java.util.Optional;

/** The language the NPC speaks. The tag is the wire value the backend reads. */
public enum NpcLanguage {
    ENGLISH("en"),
    PORTUGUESE_BR("pt-BR");

    private final String tag;

    NpcLanguage(String tag) {
        this.tag = tag;
    }

    public String tag() {
        return tag;
    }

    /** The language with this tag, or English when the tag is unknown. */
    public static NpcLanguage fromTag(String tag) {
        return parseTag(tag).orElse(ENGLISH);
    }

    /** The language with this tag, empty when the tag is unknown. The command uses it to reject bad input. */
    public static Optional<NpcLanguage> parseTag(String tag) {
        for (NpcLanguage language : values()) {
            if (language.tag.equals(tag)) {
                return Optional.of(language);
            }
        }
        return Optional.empty();
    }
}
