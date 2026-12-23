package io.github.luneto10.machiavillager.minecraft.informant;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.Barks;
import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.informant.SuspicionRules;
import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Turns what the informant overheard into the player's standing, and lets them know when it costs them. */
public final class Suspicion {
    private static final Barks EXPOSED_LINES = new Barks(
            "I hear things, you know. I thought you were one of mine.",
            "So that is what you say when I am not there. Noted.");
    private static final Barks EXPOSED_LINES_PT = new Barks(
            "Eu ouço coisas, sabia? Achei que você era dos meus.",
            "Então é isso que você diz quando eu não estou. Anotado.");

    private Suspicion() {}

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
        if (before == Faction.LOYAL && data.standingOf(player) != Faction.LOYAL) {
            Machiavillager.LOGGER.info("overheard player exposed id={}", player);
            confront(server, player);
        }
    }

    // A whisper wherever they are; silent when either of them is not in the world.
    private static void confront(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            return;
        }
        MachiavillagerLookup.find(server).ifPresent(machi -> NpcSpeech.tellPrivately(
                machi,
                player,
                NpcSpeech.inWorldLanguage(machi, EXPOSED_LINES, EXPOSED_LINES_PT).pick(ThreadLocalRandom.current())));
    }
}
