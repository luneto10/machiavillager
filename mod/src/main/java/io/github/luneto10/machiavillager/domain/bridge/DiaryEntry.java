package io.github.luneto10.machiavillager.domain.bridge;

import java.util.Objects;

/**
 * One day of his Emperor's Diary: what he wrote about that Minecraft day, in his voice.
 *
 * @param day the Minecraft day the entry is about, zero or more
 * @param text the entry, one to 600 characters
 */
public record DiaryEntry(int day, String text) {

    /** Null check only. The schema bounds the day and the length. */
    public DiaryEntry {
        Objects.requireNonNull(text, "text");
    }
}
