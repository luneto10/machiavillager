package io.github.luneto10.machiavillager.domain.book;

import io.github.luneto10.machiavillager.domain.book.BlackBookPages.Page;
import io.github.luneto10.machiavillager.domain.bridge.DiaryEntry;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The pages of his Emperor's Diary as plain text: the newest day first, each day headed by its number. The wording
 * and the empty-diary rule live here so they can be tested without the game.
 */
public final class DiaryPages {
    /** The text of the one page a diary with no entries shows. */
    public static final String EMPTY_TEXT = "Nothing happened worth writing. Yet.";
    static final String DAY_HEADING_EN = "Day ";
    static final String DAY_HEADING_PT_BR = "Dia ";

    private DiaryPages() {}

    /**
     * Each entry takes as many pages as its length needs, split the way the black book splits a note, and every page
     * of a day repeats its heading. An empty diary is one page with no heading.
     */
    public static List<Page> pages(List<DiaryEntry> entries, NpcLanguage language) {
        if (entries.isEmpty()) {
            return List.of(new Page("", EMPTY_TEXT));
        }
        List<Page> pages = new ArrayList<>();
        entries.stream()
                .sorted(Comparator.comparingInt(DiaryEntry::day).reversed())
                .forEach(entry -> {
                    String heading = dayHeading(entry.day(), language);
                    BlackBookPages.split(entry.text()).forEach(chunk -> pages.add(new Page(heading, chunk)));
                });
        return List.copyOf(pages);
    }

    /** The heading of one day, in the world's language: "Day 4" or "Dia 4". */
    public static String dayHeading(int day, NpcLanguage language) {
        return switch (language) {
            case ENGLISH -> DAY_HEADING_EN + day;
            case PORTUGUESE_BR -> DAY_HEADING_PT_BR + day;
        };
    }
}
