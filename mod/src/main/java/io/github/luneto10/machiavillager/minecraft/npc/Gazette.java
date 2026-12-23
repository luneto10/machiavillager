package io.github.luneto10.machiavillager.minecraft.npc;

import io.github.luneto10.machiavillager.domain.book.GazettePages;
import io.github.luneto10.machiavillager.domain.bridge.GazetteSection;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;

/** Builds the written book that sits on the village lectern. Server thread only. */
public final class Gazette {
    private static final String AUTHOR = "Machiavillager";

    private Gazette() {}

    /** A new written book holding one edition. */
    public static ItemStack create(int day, int edition, List<GazetteSection> sections, NpcLanguage language) {
        String title = GazettePages.name(language) + " #" + edition;
        return WrittenBook.create(title, AUTHOR, GazettePages.pages(sections, day, language));
    }

    /** True for a book he wrote, so a player's own book on a lectern is never replaced. */
    public static boolean isHis(ItemStack book) {
        WrittenBookContent content = book.get(DataComponents.WRITTEN_BOOK_CONTENT);
        return content != null && AUTHOR.equals(content.author());
    }
}
