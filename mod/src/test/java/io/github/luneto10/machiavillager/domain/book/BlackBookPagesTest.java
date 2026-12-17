package io.github.luneto10.machiavillager.domain.book;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.luneto10.machiavillager.domain.book.BlackBookPages.Page;
import io.github.luneto10.machiavillager.domain.bridge.BookEntry;
import java.util.List;
import org.junit.jupiter.api.Test;

class BlackBookPagesTest {

    @Test
    void emptyBookIsOnePageSayingHeHasNothingYet() {
        List<Page> pages = BlackBookPages.pages(List.of());

        assertEquals(List.of(new Page("", "Nothing worth writing. Yet.")), pages);
    }

    @Test
    void eachNoteIsOnePageInTheOrderItWasKept() {
        List<BookEntry> entries = List.of(
                new BookEntry("Luciano", "Gave me a pie. Suspicious generosity."),
                new BookEntry("Pulin", "Keeps to himself. Watch him."));

        assertEquals(
                List.of(
                        new Page("Luciano", "Gave me a pie. Suspicious generosity."),
                        new Page("Pulin", "Keeps to himself. Watch him.")),
                BlackBookPages.pages(entries));
    }
}
