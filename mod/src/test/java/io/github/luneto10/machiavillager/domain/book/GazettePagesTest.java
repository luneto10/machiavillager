package io.github.luneto10.machiavillager.domain.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.book.BlackBookPages.Page;
import io.github.luneto10.machiavillager.domain.bridge.GazetteSection;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.List;
import org.junit.jupiter.api.Test;

class GazettePagesTest {

    @Test
    void eachSectionStartsItsOwnPageUnderItsHeading() {
        List<Page> pages = GazettePages.pages(
                List.of(
                        new GazetteSection(GazetteSection.Kind.FRONT, "Bread is up."),
                        new GazetteSection(GazetteSection.Kind.WANTED, "Steve.")),
                12,
                NpcLanguage.ENGLISH);

        assertEquals(List.of(new Page("Front page, day 12", "Bread is up."), new Page("Wanted", "Steve.")), pages);
    }

    @Test
    void aLongSectionRunsOverAndEveryPageFits() {
        String text = "loyalty ".repeat(56).strip();

        List<Page> pages = GazettePages.pages(
                List.of(new GazetteSection(GazetteSection.Kind.PALACE, text)), 1, NpcLanguage.PORTUGUESE_BR);

        assertEquals(3, pages.size());
        assertTrue(pages.stream().allMatch(page -> page.body().length() <= BlackBookPages.PAGE_CHARS));
    }
}
