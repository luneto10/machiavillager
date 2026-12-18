package io.github.luneto10.machiavillager.domain.book;

import io.github.luneto10.machiavillager.domain.bridge.BookEntry;
import java.util.List;

/**
 * The pages of his black book as plain text. The Minecraft side turns them into a written book; the wording and the
 * one-page rule for an empty book live here so they can be tested without the game.
 */
public final class BlackBookPages {
    /** The text of the one page a book with no notes shows. */
    public static final String EMPTY_TEXT = "Nothing worth writing. Yet.";

    private BlackBookPages() {}

    /**
     * One page: the heading is the player's name, shown first in bold, and the body is the note. An empty heading
     * means no name, as on the empty book's page.
     */
    public record Page(String heading, String body) {}

    /** One page per note, in order. An empty book is one page with no heading. */
    public static List<Page> pages(List<BookEntry> entries) {
        if (entries.isEmpty()) {
            return List.of(new Page("", EMPTY_TEXT));
        }
        return entries.stream().map(entry -> new Page(entry.playerName(), entry.text())).toList();
    }
}
