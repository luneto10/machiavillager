package io.github.luneto10.machiavillager.minecraft.informant;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.informant.SuspicionRules;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Phrase;
import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;
import io.github.luneto10.machiavillager.minecraft.Titles;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Turns what the informant overheard into the player's standing, and lets them know when it costs them. */
public final class Suspicion {
    // The first warning is his own voice; the rest is the game telling the player plainly what happened.
    private static final Phrase NOTED = new Phrase(
            "My informant heard you say: \"%s\". There is still time to stop.",
            "O meu Delator ouviu você dizer: \"%s\". Ainda dá tempo de parar.");
    private static final Phrase TITLE = new Phrase("TRAITOR", "TRAIDOR");
    private static final Phrase SUBTITLE =
            new Phrase("%s spoke against the Machiavillager", "%s falou contra o Machiavillager");
    private static final Phrase WHY = new Phrase(
            "[Empire] You are a traitor now, and in the Resistance. The informant heard you say: \"%s\".",
            "[Império] Você virou traidor e agora é da resistência. O Delator ouviu você dizer: \"%s\".");
    private static final Phrase WHAT_CHANGES = new Phrase(
            "[Empire] Soldiers will warn you off, in war the secret police and officers will chase you, and the "
                    + "informant will visit you more. To be trusted again, agree with him at your next two meetings.",
            "[Império] Os soldados vão mandar você se afastar, na guerra a polícia secreta e os oficiais vão "
                    + "perseguir você, e o Delator vai visitar você mais. Para voltar a ter a confiança dele, "
                    + "concorde com ele nas próximas duas reuniões.");

    // The last thing the informant heard from each player, to quote back to them. Server thread only.
    private static final Map<UUID, String> HEARD = new HashMap<>();

    private Suspicion() {}

    /** Keeps what was heard from this player, so the verdict on it can say what it was about. */
    static void remember(UUID player, List<String> lines) {
        if (!lines.isEmpty()) {
            HEARD.put(player, lines.getLast());
        }
    }

    /** One judged report on this player. Server thread only. */
    public static void hear(MinecraftServer server, UUID player, MeetingAnswer verdict) {
        StoryData data = StoryData.get(server);
        Faction before = data.standingOf(player);
        Commitment next = SuspicionRules.overheard(
                before, data.relationships().commitmentOf(player), verdict, server.overworld().getGameTime());
        if (next.equals(data.relationships().commitmentOf(player))) {
            return;
        }
        data.setCommitment(player, next);
        if (before != Faction.LOYAL || verdict != MeetingAnswer.REFUSE) {
            return;
        }
        if (data.standingOf(player) == Faction.LOYAL) {
            warn(server, player);
            return;
        }
        Machiavillager.LOGGER.info("overheard player exposed id={}", player);
        expose(server, player);
    }

    // Everyone sees who was found out; only the traitor reads why and what it costs.
    private static void expose(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            return;
        }
        Titles.showAll(server, TITLE, SUBTITLE.with(player.getPlainTextName()));
        tell(server, id, WHY.with(HEARD.getOrDefault(id, "...")), ChatFormatting.RED);
        tell(server, id, WHAT_CHANGES, ChatFormatting.GOLD);
    }

    // Whispered by him when he is in the world; the same words from the empire when he is not.
    private static void warn(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            return;
        }
        NpcLanguage language = StoryData.get(server).npcLanguage().orElse(NpcLanguage.ENGLISH);
        String words = NOTED.with(HEARD.getOrDefault(id, "...")).in(language);
        MachiavillagerLookup.find(server)
                .ifPresentOrElse(
                        machi -> NpcSpeech.tellPrivately(machi, player, words),
                        () -> tell(server, id, new Phrase("[Empire] " + words, "[Império] " + words),
                                ChatFormatting.YELLOW));
    }

    private static void tell(MinecraftServer server, UUID id, Phrase text, ChatFormatting color) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null) {
            NpcLanguage language = StoryData.get(server).npcLanguage().orElse(NpcLanguage.ENGLISH);
            player.sendSystemMessage(Component.literal(text.in(language)).withStyle(color));
        }
    }
}
