package io.github.luneto10.machiavillager.minecraft.informant;

import io.github.luneto10.machiavillager.domain.informant.InformantRules;
import io.github.luneto10.machiavillager.domain.time.PerPlayerCooldown;
import io.github.luneto10.machiavillager.minecraft.ModEntities;
import io.github.luneto10.machiavillager.minecraft.meeting.Tellings;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ChatType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

/**
 * Rolls the dice that send the informant after a player, and lets him hear public chat. Private messages never reach
 * the public chat event, so he cannot hear them.
 */
public final class InformantSpy {
    private static PerPlayerCooldown cooldown = new PerPlayerCooldown(InformantRules.COOLDOWN_TICKS);
    // The informant out for each player, at most one each.
    private static final Map<UUID, InformantEntity> OUT = new HashMap<>();

    private InformantSpy() {}

    /** Hooks the tick and the chat. Call once from the entrypoint. */
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % InformantRules.ROLL_EVERY_TICKS == 0) {
                roll(server);
            }
        });
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, bound) -> {
            if (bound.chatType().is(ChatType.CHAT)) {
                String text = message.signedContent();
                sender.level().getServer().execute(() -> hear(sender, text));
            }
        });
        // Another world starts fresh: no visits out and no one waiting.
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            OUT.clear();
            Suspicion.forget();
            Tellings.clear();
            cooldown = new PerPlayerCooldown(InformantRules.COOLDOWN_TICKS);
        });
    }

    private static void roll(MinecraftServer server) {
        if (!spies(server)) {
            return;
        }
        long now = server.overworld().getGameTime();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (cooldown.isReady(player.getUUID(), now)
                    && ThreadLocalRandom.current().nextInt(InformantRules.rollSides(StoryData.get(server).standingOf(player.getUUID())))
                            == 0) {
                send(server, player);
            }
        }
    }

    /**
     * Sends him after this player now, without the dice or the cooldown. Empty when he does not spy in this phase,
     * one is already out for the player, the player can see the Machiavillager, or there is no good spot.
     */
    public static Optional<InformantEntity> send(MinecraftServer server, ServerPlayer player) {
        InformantEntity out = OUT.get(player.getUUID());
        if (!spies(server)
                || player.isSpectator()
                || (out != null && !out.isRemoved())
                || InformantSpot.seesMachi(player)) {
            return Optional.empty();
        }
        ServerLevel level = player.level();
        InformantEntity informant = ModEntities.INFORMANT.create(level, EntitySpawnReason.EVENT);
        Optional<BlockPos> spot = InformantSpot.find(level, player, informant);
        if (spot.isEmpty()) {
            return Optional.empty();
        }
        BlockPos at = spot.get();
        informant.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        informant.spyOn(player);
        level.addFreshEntity(informant);
        OUT.put(player.getUUID(), informant);
        cooldown.markUsed(player.getUUID(), server.overworld().getGameTime());
        return Optional.of(informant);
    }

    private static boolean spies(MinecraftServer server) {
        StoryData story = StoryData.get(server);
        return InformantRules.spies(story.progress().phase(), story.throne().heldByPlayer());
    }

    private static void hear(ServerPlayer sender, String text) {
        InformantEntity informant = OUT.get(sender.getUUID());
        if (informant != null && !informant.isRemoved()) {
            informant.hear(sender, text);
        }
    }
}
