package io.github.luneto10.machiavillager.domain.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.book.BlackBookPages.Page;
import io.github.luneto10.machiavillager.domain.bridge.BookEntry;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.List;
import org.junit.jupiter.api.Test;

class BlackBookPagesTest {

    @Test
    void emptyBookIsOnePageSayingHeHasNothingYet() {
        List<Page> pages = BlackBookPages.pages(List.of(), List.of(), NpcLanguage.ENGLISH);

        assertEquals(List.of(new Page("", "Nothing worth writing. Yet.")), pages);
    }

    @Test
    void eachNoteIsOnePageInTheOrderItWasKept() {
        List<BookEntry> entries = List.of(
                new BookEntry("Luciano", "Gave me a pie. Suspicious generosity."),
                new BookEntry("Pulin", "Quiet. Too quiet."));

        List<Page> pages = BlackBookPages.pages(entries, List.of(), NpcLanguage.ENGLISH);

        assertEquals(List.of(
                new Page("Luciano", "Gave me a pie. Suspicious generosity."),
                new Page("Pulin", "Quiet. Too quiet.")), pages);
    }

    @Test
    void noUnfinishedGoalsMeansNoLastPage() {
        List<Page> pages = BlackBookPages.pages(List.of(new BookEntry("Luciano", "Kept.")), List.of(),
                NpcLanguage.ENGLISH);

        assertEquals(1, pages.size());
    }

    @Test
    void unfinishedGoalsGetTheLastPageHeadedInEnglish() {
        List<Page> pages = BlackBookPages.pages(List.of(new BookEntry("Luciano", "Kept.")),
                List.of("Get the iron.", "Keep Ana close."), NpcLanguage.ENGLISH);

        assertEquals(new Page("Unfinished business", "- Get the iron.\n- Keep Ana close."), pages.get(pages.size() - 1));
    }

    @Test
    void unfinishedGoalsGetTheLastPageHeadedInPortuguese() {
        List<Page> pages = BlackBookPages.pages(List.of(), List.of("Pegar o ferro."), NpcLanguage.PORTUGUESE_BR);

        assertEquals(new Page("Pend\u00eancias", "- Pegar o ferro."), pages.get(pages.size() - 1));
    }

    @Test
    void pendingGoalsAloneStillLeaveTheEmptyPageBeforeThem() {
        List<Page> pages = BlackBookPages.pages(List.of(), List.of("Win."), NpcLanguage.ENGLISH);

        assertEquals(List.of(new Page("", "Nothing worth writing. Yet."), new Page("Unfinished business", "- Win.")),
                pages);
    }

    @Test
    void aLongNoteRunsOverSeveralPagesWithoutSplittingAWord() {
        String text = "word ".repeat(120).strip();

        var pages = BlackBookPages.pages(List.of(new BookEntry("Luciano", text)), List.of(), NpcLanguage.ENGLISH);

        assertTrue(pages.size() > 1);
        for (Page page : pages) {
            assertEquals("Luciano", page.heading());
            assertTrue(page.body().length() <= BlackBookPages.PAGE_CHARS);
            assertTrue(page.body().matches("(word ?)+"));
        }
    }

    @Test
    void aWordLongerThanAPageIsCutWhereThePageEnds() {
        var chunks = BlackBookPages.split("x".repeat(BlackBookPages.PAGE_CHARS + 5));

        assertEquals(2, chunks.size());
        assertEquals(BlackBookPages.PAGE_CHARS, chunks.get(0).length());
    }
}
