package io.github.luneto10.machiavillager.minecraft.world;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Looks players up by id, so the lookups written all over the mod say the same thing the same way. */
public final class Players {
    private Players() {}

    /** The player if they are online on this server, in any level; null when they are not. */
    public static ServerPlayer online(ServerLevel level, UUID id) {
        return level.getServer().getPlayerList().getPlayer(id);
    }

    /** The player's name when they are in this level, or the id as text so a log line is never empty. */
    public static String nameOf(ServerLevel level, UUID id) {
        Player player = level.getPlayerByUUID(id);
        return player != null ? player.getPlainTextName() : id.toString();
    }
}
