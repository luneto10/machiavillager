package io.github.luneto10.machiavillager.domain.bridge;

import java.util.Objects;

/**
 * One note in his black book: the player it is about, and the text he wrote about them, in his voice.
 *
 * @param playerName the player's name, one to sixteen characters
 * @param text the note, one to 256 characters
 */
public record BookEntry(String playerName, String text) {

    /** Null checks only. The schema bounds the lengths. */
    public BookEntry {
        Objects.requireNonNull(playerName, "player_name");
        Objects.requireNonNull(text, "text");
    }
}
