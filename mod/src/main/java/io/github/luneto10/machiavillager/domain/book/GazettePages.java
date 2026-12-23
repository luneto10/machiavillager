package io.github.luneto10.machiavillager.domain.book;

import io.github.luneto10.machiavillager.domain.book.BlackBookPages.Page;
import io.github.luneto10.machiavillager.domain.bridge.GazetteSection;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.ArrayList;
import java.util.List;

/**
 * The pages of one Gazette edition as plain text: each section starts its own page under its heading. Headings fit
 * one book line of 19 characters.
 */
public final class GazettePages {

    private GazettePages() {}

    /** A long section runs over to more pages, split the way the black book splits a note. */
    public static List<Page> pages(List<GazetteSection> sections, int day, NpcLanguage language) {
        List<Page> pages = new ArrayList<>();
        sections.forEach(section -> BlackBookPages.split(section.text())
                .forEach(chunk -> pages.add(new Page(heading(section.kind(), day, language), chunk))));
        return List.copyOf(pages);
    }

    /** The paper's name, short enough for the sign and the book title. */
    public static String name(NpcLanguage language) {
        return switch (language) {
            case ENGLISH -> "The Gazette";
            case PORTUGUESE_BR -> "A Gazeta";
        };
    }

    // The front page carries the day, so a reader knows how old the paper is.
    private static String heading(GazetteSection.Kind kind, int day, NpcLanguage language) {
        boolean portuguese = language == NpcLanguage.PORTUGUESE_BR;
        return switch (kind) {
            case FRONT -> (portuguese ? "Capa, dia " : "Front page, day ") + day;
            case PALACE -> portuguese ? "Visto do pal\u00e1cio" : "From the palace";
            case SOURCE -> portuguese ? "Fonte an\u00f4nima" : "Anonymous source";
            case WANTED -> portuguese ? "Procurados" : "Wanted";
        };
    }
}
