package io.github.luneto10.machiavillager.minecraft.informant;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.informant.SuspicionRules;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Phrase;
import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.informant.VerdictRules;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.Inventories;
import io.github.luneto10.machiavillager.minecraft.comeback.ComebackData;
import io.github.luneto10.machiavillager.minecraft.meeting.Tellings;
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
import net.minecraft.world.item.Items;

/** Turns what the informant overheard into the player's standing, and what being found out costs them. */
public final class Suspicion {
    // The first warning is his own voice; the rest is the game telling the player plainly what happened.
    private static final Phrase NOTED = new Phrase(
            "My informant heard: \"%s\". You can still stop.",
            "O Delator ouviu: \"%s\". Ainda dá tempo de parar.");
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

    // He calls them in for it: what was heard, the verdict and the price, which is taken as he says it.
    private static void expose(MinecraftServer server, UUID id) {
        String heard = HEARD.getOrDefault(id, "...");
        ComebackData.get(server).markDeserter(id);
        Tellings.add(
                server,
                id,
                () -> StoryData.get(server).standingOf(id) == Faction.RESISTANCE,
                player -> sentence(player, heard));
    }

    private static List<String> sentence(ServerPlayer player, String heard) {
        MinecraftServer server = player.level().getServer();
        int taken = Inventories.take(
                player, Items.EMERALD, VerdictRules.fine(Inventories.count(player, Items.EMERALD)));
        BridgeLifecycle.reportGameEvent(player, GameEventKind.TRAITOR_EXPOSED);
        NpcLanguage language = StoryData.get(server).npcLanguage().orElse(NpcLanguage.ENGLISH);
        return VerdictRules.speech(player.getPlainTextName(), heard, taken).stream()
                .map(line -> line.in(language))
                .toList();
    }

    /** Another world starts with nobody heard. */
    static void forget() {
        HEARD.clear();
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
