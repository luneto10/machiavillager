package io.github.luneto10.machiavillager.minecraft.npc;

import io.github.luneto10.machiavillager.domain.book.BlackBookPages;
import io.github.luneto10.machiavillager.domain.bridge.BookEntry;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** Builds the written book he drops on death: his black book, one page per note. Server thread only. */
public final class BlackBook {
    private static final String TITLE = "The Black Book";
    private static final String AUTHOR = "Machiavillager";

    private BlackBook() {}

    /**
     * A new written book holding every note as a page, then the unfinished goals on their own page. The notes are read
     * here; the lists are not kept.
     */
    public static ItemStack create(List<BookEntry> entries, List<String> pending, NpcLanguage language) {
        return WrittenBook.create(TITLE, AUTHOR, BlackBookPages.pages(entries, pending, language));
    }
}
