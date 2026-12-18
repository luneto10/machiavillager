package io.github.luneto10.machiavillager.minecraft.scepter;

import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.scepter.Throne;
import io.github.luneto10.machiavillager.minecraft.army.Recruiting;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

/**
 * Who holds the Scepter, and how it changes hands. A player takes it by killing the ruler; it goes back to the
 * Machiavillager when the holder dies of anything else, or when the reign runs out because the army deserts. Every
 * change shows a title to all players. Server thread only.
 */
public final class Scepter {
    private static final int CHECK_EVERY_TICKS = 20;

    private Scepter() {}

    /** Hooks the death of players and the server tick. Call once from the entrypoint. */
    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer victim) {
                onPlayerDied(victim, source);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % CHECK_EVERY_TICKS == 0) {
                checkReign(server);
            }
        });
    }

    /** He was killed, by this player or by nobody (null). Called from his death handling. */
    public static void onMachiavillagerKilled(MinecraftServer server, ServerPlayer killer) {
        UUID killerId = killer == null ? null : killer.getUUID();
        pass(server, StoryData.get(server).throne().afterHeDied(killerId, now(server)));
    }

    private static void onPlayerDied(ServerPlayer victim, DamageSource source) {
        MinecraftServer server = victim.level().getServer();
        UUID killer = source.getEntity() instanceof ServerPlayer player ? player.getUUID() : null;
        pass(server, StoryData.get(server).throne().afterPlayerDied(victim.getUUID(), killer, now(server)));
    }

    // The army deserts a player who rules too long, sooner the more rebels he has conscripted.
    private static void checkReign(MinecraftServer server) {
        Throne throne = StoryData.get(server).throne();
        if (throne.reignOver(now(server), Recruiting.rebels(server))) {
            pass(server, throne.returnedToHim(now(server)));
        }
    }

    /** Hands the Scepter over, whatever the rules say: used by the rules above and by the operator command. */
    public static void pass(MinecraftServer server, Throne next) {
        StoryData data = StoryData.get(server);
        Throne before = data.throne();
        if (next.equals(before)) {
            return;
        }
        data.setThrone(next);
        ScepterItem.removeAll(server);
        if (before.heldByPlayer()) {
            // The ruler he overthrew is the Resistance now, and the empire will not forget it.
            data.setFaction(before.holder(), Faction.RESISTANCE);
        }
        if (next.heldByPlayer()) {
            data.setFaction(next.holder(), Faction.LOYAL);
            ServerPlayer ruler = server.getPlayerList().getPlayer(next.holder());
            if (ruler != null) {
                ScepterItem.give(ruler);
            }
        }
        announce(server, data, next);
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    // A title for every player, with the vanilla /title command, so no client mod is needed.
    private static void announce(MinecraftServer server, StoryData data, Throne throne) {
        boolean portuguese = data.npcLanguage().orElse(NpcLanguage.ENGLISH) == NpcLanguage.PORTUGUESE_BR;
        String title;
        String subtitle;
        if (throne.heldByPlayer()) {
            ServerPlayer ruler = server.getPlayerList().getPlayer(throne.holder());
            String name = ruler == null ? "?" : ruler.getName().getString();
            title = portuguese ? "O DITADOR CAIU" : "THE DICTATOR HAS FALLEN";
            subtitle = portuguese ? name + " empunha o Cetro" : name + " holds the Scepter";
        } else {
            title = portuguese ? "O DITADOR RETORNA" : "THE DICTATOR RETURNS";
            subtitle = portuguese ? "O Machiavillager retoma o Cetro" : "The Machiavillager takes the Scepter back";
        }
        run(server, "title @a subtitle {\"text\":\"" + subtitle + "\",\"color\":\"yellow\"}");
        run(server, "title @a title {\"text\":\"" + title + "\",\"bold\":true,\"color\":\"gold\"}");
    }

    private static void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }
}
