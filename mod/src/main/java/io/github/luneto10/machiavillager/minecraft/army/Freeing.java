package io.github.luneto10.machiavillager.minecraft.army;

import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;

/**
 * The counter-play: a player who sneaks and uses a golden apple on a soldier deprograms it. The soldier is a villager
 * again, and the player is now on the Resistance's side. Server thread only.
 */
public final class Freeing {
    private Freeing() {}

    /** Hooks the use of an item on an entity. Call once from the entrypoint. */
    public static void register() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            boolean frees = hand == InteractionHand.MAIN_HAND
                    && player.isShiftKeyDown()
                    && player.getItemInHand(hand).is(Items.GOLDEN_APPLE)
                    && entity instanceof SoldierEntity;
            if (!frees) {
                return InteractionResult.PASS;
            }
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                free(serverLevel, serverPlayer, (SoldierEntity) entity);
            }
            return InteractionResult.SUCCESS;
        });
    }

    private static void free(ServerLevel level, ServerPlayer player, SoldierEntity soldier) {
        // The apple is spent, except in creative.
        player.getItemInHand(InteractionHand.MAIN_HAND).consume(1, player);
        Recruiting.free(level, soldier);
        StoryData.get(level.getServer()).setFaction(player.getUUID(), Faction.RESISTANCE);
        player.sendSystemMessage(Component.literal("The soldier is free. You stand with the Resistance now."));
    }
}
