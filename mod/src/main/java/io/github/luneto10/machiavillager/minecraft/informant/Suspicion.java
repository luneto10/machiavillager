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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Turns what the informant overheard into the player's standing, and what being found out costs them. */
public final class Suspicion {
    // The first warning is his own voice; the rest is the game telling the player plainly what happened.
    private static final Phrase NOTED = new Phrase(
            "My informant heard you say: \"%s\". There is still time to stop.",
            "O meu Delator ouviu você dizer: \"%s\". Ainda dá tempo de parar.");
    // The last thing the informant heard from each player, to quote back to them. Server thread only.
    private static final Map<UUID, String> HEARD = new HashMap<>();
    // Traitors he still has to call in, with what was heard from each. Not saved: a restart drops the meeting.
    private static final Map<UUID, String> UNSENTENCED = new HashMap<>();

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

    // He calls them in for it; someone who turned summonses off hears the same words as whispers, at once.
    private static void expose(MinecraftServer server, UUID id) {
        UNSENTENCED.put(id, HEARD.getOrDefault(id, "..."));
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null || !StoryData.get(server).isOptedOut(id)) {
            return;
        }
        MachiavillagerLookup.find(server).ifPresent(machi ->
                sentence(player).forEach(line -> NpcSpeech.tellPrivately(machi, player, line)));
    }

    /** The traitors still waiting to be told. A player who has won back their loyalty is no longer one. */
    public static List<UUID> unsentenced(MinecraftServer server) {
        UNSENTENCED.keySet().removeIf(id -> StoryData.get(server).standingOf(id) != Faction.RESISTANCE);
        return List.copyOf(UNSENTENCED.keySet());
    }

    /**
     * Carries out the sentence on a traitor he has in front of him: takes the fine, has the Gazette told, and gives
     * the lines he says about it, in the world's language.
     */
    public static List<String> sentence(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        String heard = UNSENTENCED.remove(player.getUUID());
        if (heard == null) {
            return List.of();
        }
        int taken = take(player, VerdictRules.fine(emeralds(player)));
        BridgeLifecycle.reportGameEvent(player, GameEventKind.TRAITOR_EXPOSED);
        NpcLanguage language = StoryData.get(server).npcLanguage().orElse(NpcLanguage.ENGLISH);
        return VerdictRules.speech(player.getPlainTextName(), heard, taken).stream()
                .map(line -> line.in(language))
                .toList();
    }

    /** Another world starts with nobody heard and nobody waiting. */
    static void forget() {
        HEARD.clear();
        UNSENTENCED.clear();
    }

    private static int emeralds(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(Items.EMERALD)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static int take(ServerPlayer player, int amount) {
        Inventory inventory = player.getInventory();
        int left = amount;
        for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(Items.EMERALD)) {
                int part = Math.min(left, stack.getCount());
                stack.shrink(part);
                left -= part;
            }
        }
        return amount - left;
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
