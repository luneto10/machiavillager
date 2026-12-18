package io.github.luneto10.machiavillager.minecraft.story;

import io.github.luneto10.machiavillager.domain.bridge.LedgerFacts;
import io.github.luneto10.machiavillager.domain.ledger.PlayerLedger;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Keeps each player's ledger: the counts, the day first met and the day last seen. A player who comes back after
 * being away long enough is marked, so he remarks on it once. Server thread only.
 */
public final class PlayerLedgers {
    private PlayerLedgers() {}

    /** Hooks the join and the leave of every player. Call once from the entrypoint. */
    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.getPlayer(), server));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onLeave(handler.getPlayer(), server));
    }

    /** Changes one player's ledger on the current world day. */
    public static void count(MinecraftServer server, UUID player, UnaryOperator<PlayerLedger> change) {
        StoryData.get(server).updateLedger(player, today(server), change);
    }

    /** The ledger as the backend reads it today, empty until the player has joined the world. */
    public static Optional<LedgerFacts> factsOf(MinecraftServer server, UUID player) {
        int today = today(server);
        return StoryData.get(server).ledgerOf(player).map(ledger -> ledger.facts(today));
    }

    // Marks a return first, then makes sure the ledger exists: a first join has nothing to compare with.
    private static void onJoin(ServerPlayer player, MinecraftServer server) {
        StoryData data = StoryData.get(server);
        int today = today(server);
        UUID uuid = player.getUUID();
        data.ledgerOf(uuid).filter(ledger -> ledger.returnsOn(today)).ifPresent(ledger -> data.markReturned(uuid));
        data.updateLedger(uuid, today, UnaryOperator.identity());
    }

    // The last seen day is the day he left, so the next join can tell how long he was away.
    private static void onLeave(ServerPlayer player, MinecraftServer server) {
        int today = today(server);
        count(server, player.getUUID(), ledger -> ledger.leftOn(today));
    }

    // Counted on the overworld, so every dimension agrees on the day.
    private static int today(MinecraftServer server) {
        return PlayerLedger.dayOf(server.overworld().getGameTime());
    }
}
