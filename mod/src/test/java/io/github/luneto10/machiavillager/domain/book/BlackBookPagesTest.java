package io.github.luneto10.machiavillager.domain.book;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
