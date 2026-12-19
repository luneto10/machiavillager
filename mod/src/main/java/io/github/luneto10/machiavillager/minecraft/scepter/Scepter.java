package io.github.luneto10.machiavillager.minecraft.scepter;

import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.language.Phrase;
import io.github.luneto10.machiavillager.domain.scepter.Throne;
import io.github.luneto10.machiavillager.minecraft.ModItems;
import io.github.luneto10.machiavillager.minecraft.TokenItems;
import io.github.luneto10.machiavillager.minecraft.Titles;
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
        pass(server, StoryData.get(server).throne().afterHeDied(killerId, now(server)), true);
    }

    private static void onPlayerDied(ServerPlayer victim, DamageSource source) {
        MinecraftServer server = victim.level().getServer();
        UUID killer = source.getEntity() instanceof ServerPlayer player ? player.getUUID() : null;
        pass(server, StoryData.get(server).throne().afterPlayerDied(victim.getUUID(), killer, now(server)), true);
    }

    // The army deserts a player who rules too long, sooner the more rebels he has conscripted.
    private static void checkReign(MinecraftServer server) {
        Throne throne = StoryData.get(server).throne();
        if (throne.reignOver(now(server), Recruiting.rebels(server))) {
            pass(server, throne.returnedToHim(now(server)), true);
        }
    }

    /** Hands the Scepter over with no grudge: the operator command uses it, and it leaves every faction alone. */
    public static void pass(MinecraftServer server, Throne next) {
        pass(server, next, false);
    }

    // A story change (a coup, or the army deserting) makes the overthrown ruler the Resistance and the new one Loyal.
    private static void pass(MinecraftServer server, Throne next, boolean grudge) {
        StoryData data = StoryData.get(server);
        Throne before = data.throne();
        if (next.equals(before)) {
            return;
        }
        data.setThrone(next);
        TokenItems.removeAll(server, ModItems.SCEPTER);
        if (grudge && before.heldByPlayer()) {
            // The ruler he overthrew is the Resistance now, and the empire will not forget it.
            data.setFaction(before.holder(), Faction.RESISTANCE);
        }
        if (grudge && next.heldByPlayer()) {
            data.setFaction(next.holder(), Faction.LOYAL);
        }
        if (next.heldByPlayer()) {
            ServerPlayer ruler = server.getPlayerList().getPlayer(next.holder());
            if (ruler != null) {
                TokenItems.give(ruler, ModItems.SCEPTER);
            }
        }
        announce(server, next);
        if (grudge) {
            tell(server, next.holder(), GameEventKind.TOOK_SCEPTER);
            tell(server, before.holder(), GameEventKind.LOST_SCEPTER);
        }
    }

    // Tells the backend what happened to a player who holds or held the Scepter; offline players are skipped.
    private static void tell(MinecraftServer server, java.util.UUID player, GameEventKind kind) {
        ServerPlayer online = player == null ? null : server.getPlayerList().getPlayer(player);
        if (online != null) {
            BridgeLifecycle.reportGameEvent(online, kind);
        }
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    private static final Phrase FALLEN_TITLE = new Phrase("THE DICTATOR HAS FALLEN", "O DITADOR CAIU");
    private static final Phrase FALLEN_SUBTITLE = new Phrase("%s holds the Scepter", "%s empunha o Cetro");
    private static final Phrase RETURNS_TITLE = new Phrase("THE DICTATOR RETURNS", "O DITADOR RETORNA");
    private static final Phrase RETURNS_SUBTITLE =
            new Phrase("The Machiavillager takes the Scepter back", "O Machiavillager retoma o Cetro");

    private static void announce(MinecraftServer server, Throne throne) {
        if (throne.heldByPlayer()) {
            ServerPlayer ruler = server.getPlayerList().getPlayer(throne.holder());
            String name = ruler == null ? "?" : ruler.getName().getString();
            Titles.showAll(server, FALLEN_TITLE, FALLEN_SUBTITLE.with(name));
        } else {
            Titles.showAll(server, RETURNS_TITLE, RETURNS_SUBTITLE);
        }
    }
}
