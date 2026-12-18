package io.github.luneto10.machiavillager.minecraft.npc;

import io.github.luneto10.machiavillager.domain.book.BlackBookPages;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/** Turns plain pages into a written book with a title and author. Shared by his books. Server thread only. */
final class WrittenBook {
    // A fresh book, not a copy of a copy, so the generation stays at the original.
    private static final int ORIGINAL_GENERATION = 0;

    private WrittenBook() {}

    /** A new written book holding these pages, read-only as every written book is. */
    static ItemStack create(String title, String author, List<BlackBookPages.Page> pages) {
        List<Filterable<Component>> bookPages = pages.stream()
                .map(WrittenBook::page)
                .map(Filterable::passThrough)
                .toList();
        // Resolved already: the pages hold plain text, with no selectors left to fill in.
        WrittenBookContent content = new WrittenBookContent(
                Filterable.passThrough(title), author, ORIGINAL_GENERATION, bookPages, true);
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, content);
        return book;
    }

    // The heading in bold on the first line, a blank line, then the text. An empty heading leaves it out.
    private static Component page(BlackBookPages.Page page) {
        if (page.heading().isEmpty()) {
            return Component.literal(page.body());
        }
        return Component.literal(page.heading())
                .withStyle(Style.EMPTY.withBold(true))
                .append(Component.literal("\n\n" + page.body()));
    }
}
