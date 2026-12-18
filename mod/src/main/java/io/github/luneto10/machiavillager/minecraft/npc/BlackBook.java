package io.github.luneto10.machiavillager.minecraft.npc;

import io.github.luneto10.machiavillager.domain.book.BlackBookPages;
import io.github.luneto10.machiavillager.domain.bridge.BookEntry;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/** Builds the written book he drops on death: his black book, one page per note. Server thread only. */
public final class BlackBook {
    private static final String TITLE = "The Black Book";
    private static final String AUTHOR = "Machiavillager";
    // A fresh book, not a copy of a copy, so the generation stays at the original.
    private static final int ORIGINAL_GENERATION = 0;

    private BlackBook() {}

    /**
     * A new written book holding every note as a page, then the unfinished goals on their own page. The notes are read
     * here; the lists are not kept.
     */
    public static ItemStack create(List<BookEntry> entries, List<String> pending, NpcLanguage language) {
        List<Filterable<Component>> pages = BlackBookPages.pages(entries, pending, language).stream()
                .map(BlackBook::page)
                .map(Filterable::passThrough)
                .toList();
        // Resolved already: the pages hold plain text, with no selectors left to fill in.
        WrittenBookContent content = new WrittenBookContent(
                Filterable.passThrough(TITLE), AUTHOR, ORIGINAL_GENERATION, pages, true);
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, content);
        return book;
    }

    // The name in bold on the first line, a blank line, then the note. An empty heading leaves the name out.
    private static Component page(BlackBookPages.Page page) {
        if (page.heading().isEmpty()) {
            return Component.literal(page.body());
        }
        return Component.literal(page.heading())
                .withStyle(Style.EMPTY.withBold(true))
                .append(Component.literal("\n\n" + page.body()));
    }
}
