package io.github.luneto10.machiavillager.domain.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.book.BlackBookPages.Page;
import io.github.luneto10.machiavillager.domain.bridge.DiaryEntry;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.List;
import org.junit.jupiter.api.Test;

class DiaryPagesTest {

    @Test
    void emptyDiaryIsOnePageWithNoHeading() {
        List<Page> pages = DiaryPages.pages(List.of(), NpcLanguage.ENGLISH);

        assertEquals(List.of(new Page("", "Nothing happened worth writing. Yet.")), pages);
    }

    @Test
    void newestDayComesFirst() {
        List<DiaryEntry> entries = List.of(new DiaryEntry(2, "Quiet."), new DiaryEntry(5, "Bread."));

        List<Page> pages = DiaryPages.pages(entries, NpcLanguage.ENGLISH);

        assertEquals(List.of(new Page("Day 5", "Bread."), new Page("Day 2", "Quiet.")), pages);
    }

    @Test
    void theHeadingIsInThePortugueseOfTheWorldWhenItIsPortuguese() {
        List<Page> pages = DiaryPages.pages(List.of(new DiaryEntry(3, "Pão.")), NpcLanguage.PORTUGUESE_BR);

        assertEquals("Dia 3", pages.get(0).heading());
    }

    @Test
    void aLongDayRunsOverOntoPagesThatRepeatItsHeading() {
        String text = "word ".repeat(100).strip();

        List<Page> pages = DiaryPages.pages(List.of(new DiaryEntry(7, text)), NpcLanguage.ENGLISH);

        assertTrue(pages.size() > 1);
        for (Page page : pages) {
            assertEquals("Day 7", page.heading());
            assertTrue(page.body().length() <= BlackBookPages.PAGE_CHARS);
        }
    }
}
