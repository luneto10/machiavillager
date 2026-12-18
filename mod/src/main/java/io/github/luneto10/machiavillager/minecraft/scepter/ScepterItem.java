package io.github.luneto10.machiavillager.minecraft.scepter;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The token of power: a golden hoe named as the Scepter, with a glint. Who rules is saved in the story, not read from
 * the item, so a token left on the ground or kept in a chest rules nothing. Server thread only.
 */
final class ScepterItem {
    private static final String NAME = "Scepter of the Emerald Empire";

    private ScepterItem() {}

    static ItemStack create() {
        ItemStack scepter = new ItemStack(Items.GOLDEN_HOE);
        scepter.set(DataComponents.CUSTOM_NAME, Component.literal(NAME));
        scepter.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return scepter;
    }

    private static boolean isScepter(ItemStack stack) {
        return stack.is(Items.GOLDEN_HOE) && NAME.equals(stack.getHoverName().getString());
    }

    /** Takes every Scepter token out of every online player's inventory. */
    static void removeAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                if (isScepter(inventory.getItem(slot))) {
                    inventory.setItem(slot, ItemStack.EMPTY);
                }
            }
        }
    }

    /** Puts one token in this player's inventory. */
    static void give(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        if (!inventory.add(create())) {
            player.spawnAtLocation(player.level(), create());
        }
    }
}
