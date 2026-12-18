package io.github.luneto10.machiavillager.minecraft.npc;

import io.github.luneto10.machiavillager.domain.book.DiaryPages;
import io.github.luneto10.machiavillager.domain.bridge.DiaryEntry;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** Builds the written book he carries and drops on death: his Emperor's Diary, one day per entry. Server thread only. */
public final class Diary {
    private static final String TITLE = "The Emperor's Diary";
    private static final String AUTHOR = "Machiavillager";

    private Diary() {}

    /** A new written book with every day as pages, newest first. The entries are read here; the list is not kept. */
    public static ItemStack create(List<DiaryEntry> entries, NpcLanguage language) {
        return WrittenBook.create(TITLE, AUTHOR, DiaryPages.pages(entries, language));
    }
}
