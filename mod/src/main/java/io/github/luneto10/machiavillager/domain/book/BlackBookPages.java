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
    static final String PENDING_HEADING_PT_BR = "Pend\u00eancias";

    private BlackBookPages() {}

    /**
     * One page: the heading is the player's name, shown first in bold, and the body is the note. An empty heading
     * means no name, as on the empty book's page.
     */
    public record Page(String heading, String body) {}

    /**
     * One page per note, in order; an empty book is one page with no heading. Unfinished goals, when there are any,
     * come last on their own page, headed in the world's language.
     */
    public static List<Page> pages(List<BookEntry> entries, List<String> pending, NpcLanguage language) {
        List<Page> pages = new ArrayList<>();
        if (entries.isEmpty()) {
            pages.add(new Page("", EMPTY_TEXT));
        } else {
            entries.forEach(entry -> pages.add(new Page(entry.playerName(), entry.text())));
        }
        if (!pending.isEmpty()) {
            String goals = pending.stream().map(text -> "- " + text).collect(Collectors.joining("\n"));
            pages.add(new Page(pendingHeading(language), goals));
        }
        return List.copyOf(pages);
    }

    /** The heading of the unfinished goals page, in the world's language. */
    public static String pendingHeading(NpcLanguage language) {
        return switch (language) {
            case ENGLISH -> PENDING_HEADING_EN;
            case PORTUGUESE_BR -> PENDING_HEADING_PT_BR;
        };
    }
}
