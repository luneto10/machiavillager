package io.github.luneto10.machiavillager.minecraft.story;

import io.github.luneto10.machiavillager.minecraft.comeback.ComebackData;
import io.github.luneto10.machiavillager.minecraft.gazette.GazetteData;
import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.settings.ServerSettings;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Erases his memory of one world: the chat and notes the backend keeps, the Black Book, the goals and the gossip
 * state. Affinity, story progress and settings stay. Server thread only.
 */
public final class MemoryWipe {
    private MemoryWipe() {}

    /** Registers the payload a config screen sends to ask for a wipe, and its handler. Call once from the entrypoint. */
    public static void register() {
        MemoryWipePayload.register();
        ServerPlayNetworking.registerGlobalReceiver(MemoryWipePayload.TYPE, MemoryWipe::onRequest);
    }

    /** Erases his memory of this world now, and tells the backend. Server thread. */
    public static void wipe(MinecraftServer server) {
        StoryData data = StoryData.get(server);
        data.setBlackBook(List.of());
        data.setDiary(List.of());
        GazetteData.get(server).forget();
        ComebackData.get(server).forget();
        data.setPending(List.of());
        data.clearGossip();
        data.clearRequestState();
        // The ledgers and the return marks go too: a wiped world starts with nobody counted.
        data.clearLedgers();
        // The backend drops the goals these debts point to, so they go too.
        data.setDebts(List.of());
        BridgeLifecycle.memoryWiped();
        Machiavillager.LOGGER.info("his memory of this world is erased");
    }

    // Runs on the network thread; the work is posted to the server thread, where the rights are checked again.
    private static void onRequest(MemoryWipePayload payload, ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        MinecraftServer server = context.server();
        server.execute(() -> request(player, server));
    }

    // Server thread. The client's view of the rights is never trusted, so the check repeats here.
    private static void request(ServerPlayer player, MinecraftServer server) {
        if (!ServerSettings.canEdit(player, server)) {
            Machiavillager.LOGGER.info("memory wipe refused player={}", player.getPlainTextName());
            return;
        }
        wipe(server);
    }
}
