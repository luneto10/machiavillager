package io.github.luneto10.machiavillager.minecraft.meeting;

import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Things he has to say to a player's face: each waits here until he can call them in. Not saved: a restart drops the
 * meeting, never what already happened to the player. Server thread only.
 */
public final class Tellings {
    private record Telling(BooleanSupplier stands, Function<ServerPlayer, List<String>> lines) {}

    private static final Map<UUID, List<Telling>> WAITING = new HashMap<>();

    private Tellings() {}

    /**
     * Has him tell this player something. {@code stands} says whether it is still true; {@code lines} is read once, as
     * he says it. A player who turned summonses off hears it as whispers, at once when they are online.
     */
    public static void add(
            MinecraftServer server, UUID id, BooleanSupplier stands, Function<ServerPlayer, List<String>> lines) {
        WAITING.computeIfAbsent(id, key -> new ArrayList<>()).add(new Telling(stands, lines));
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null && StoryData.get(server).isOptedOut(id)) {
            MachiavillagerLookup.find(server).ifPresent(machi ->
                    deliver(player).forEach(line -> NpcSpeech.tellPrivately(machi, player, line)));
        }
    }

    /** The players he still has something true to tell. */
    public static List<UUID> waiting() {
        WAITING.values().forEach(tellings -> tellings.removeIf(telling -> !telling.stands().getAsBoolean()));
        WAITING.values().removeIf(List::isEmpty);
        return List.copyOf(WAITING.keySet());
    }

    /** Everything waiting for this player, in order, and forgets it. */
    static List<String> deliver(ServerPlayer player) {
        List<Telling> tellings = WAITING.remove(player.getUUID());
        if (tellings == null) {
            return List.of();
        }
        return tellings.stream()
                .filter(telling -> telling.stands().getAsBoolean())
                .flatMap(telling -> telling.lines().apply(player).stream())
                .toList();
    }

    /** Another world starts with nothing to tell. */
    public static void clear() {
        WAITING.clear();
    }
}
