package io.github.luneto10.machiavillager.domain.language;

/** One text in both languages the mod speaks, so a caller picks by the world's language and never repeats a branch. */
public record Phrase(String english, String portuguese) {
    /** The text in this language. */
    public String in(NpcLanguage language) {
        return language == NpcLanguage.PORTUGUESE_BR ? portuguese : english;
    }

    /** The same pair with a name put where the text has {@code %s}. */
    public Phrase with(String name) {
        return new Phrase(english.formatted(name), portuguese.formatted(name));
    }
}
