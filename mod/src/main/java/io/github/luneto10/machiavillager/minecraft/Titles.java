package io.github.luneto10.machiavillager.minecraft;

import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Phrase;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.minecraft.server.MinecraftServer;

/** Shows a big title to every player with the vanilla /title command, so no client mod is needed. */
public final class Titles {
    private Titles() {}

    /** Shows this title and subtitle to all, in the language of the world. */
    public static void showAll(MinecraftServer server, Phrase title, Phrase subtitle) {
        NpcLanguage language = StoryData.get(server).npcLanguage().orElse(NpcLanguage.ENGLISH);
        run(server, "title @a subtitle {\"text\":\"" + subtitle.in(language) + "\",\"color\":\"yellow\"}");
        run(server, "title @a title {\"text\":\"" + title.in(language) + "\",\"bold\":true,\"color\":\"gold\"}");
    }

    private static void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }
}
