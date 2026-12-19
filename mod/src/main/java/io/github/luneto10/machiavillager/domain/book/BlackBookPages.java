package io.github.luneto10.machiavillager.domain.book;

import io.github.luneto10.machiavillager.domain.bridge.BookEntry;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The pages of his black book as plain text. The Minecraft side turns them into a written book; the wording and the
 * one-page rule for an empty book live here so they can be tested without the game.
 */
public final class BlackBookPages {
    /** The text of the one page a book with no notes shows. */
    public static final String EMPTY_TEXT = "Nothing worth writing. Yet.";
    static final String PENDING_HEADING_EN = "Unfinished business";
    /** How many characters of a note one page holds under its heading: more is cut off by the book. A longer note runs over. */
    static final int PAGE_CHARS = 160;

    static final String PENDING_HEADING_PT_BR = "Pend\u00eancias";

    private BlackBookPages() {}

    /**
     * One page: the heading is the player's name, shown first in bold, and the body is the note. An empty heading
     * means no name, as on the empty book's page.
     */
    public record Page(String heading, String body) {}

    /**
     * A note takes as many pages as its length needs, never splitting a word; a later page repeats the player's name.
     * An empty book is one page with no heading. Unfinished goals, when there are any, come last, headed in the
     * world's language.
     */
    public static List<Page> pages(List<BookEntry> entries, List<String> pending, NpcLanguage language) {
        List<Page> pages = new ArrayList<>();
        if (entries.isEmpty()) {
            pages.add(new Page("", EMPTY_TEXT));
        } else {
            entries.forEach(entry -> split(entry.text())
                    .forEach(chunk -> pages.add(new Page(entry.playerName(), chunk))));
        }
        if (!pending.isEmpty()) {
            String goals = pending.stream().map(text -> "- " + text).collect(Collectors.joining("\n"));
            pages.add(new Page(pendingHeading(language), goals));
        }
        return List.copyOf(pages);
    }

    /** The text cut into pieces of at most PAGE_CHARS, each ending at a space where one fits. */
    static List<String> split(String text) {
        List<String> chunks = new ArrayList<>();
        String rest = text.strip();
        while (rest.length() > PAGE_CHARS) {
            int cut = rest.lastIndexOf(' ', PAGE_CHARS);
            // A word longer than a page has no space to cut at, so it is cut where the page ends.
            if (cut <= 0) {
                cut = PAGE_CHARS;
            }
            chunks.add(rest.substring(0, cut).strip());
            rest = rest.substring(cut).strip();
        }
        chunks.add(rest);
        return chunks;
    }

    /** The heading of the unfinished goals page, in the world's language. */
    public static String pendingHeading(NpcLanguage language) {
        return switch (language) {
            case ENGLISH -> PENDING_HEADING_EN;
            case PORTUGUESE_BR -> PENDING_HEADING_PT_BR;
        };
    }
}
