package io.github.luneto10.machiavillager.minecraft;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Story items that exist once and travel with their holder, such as the Scepter. The story saves who holds the power;
 * these only keep the item in step with it. Server thread only.
 */
public final class TokenItems {
    private TokenItems() {}

    /** Takes every copy of this item out of every online player's inventory. */
    public static void removeAll(MinecraftServer server, Item item) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                if (inventory.getItem(slot).is(item)) {
                    inventory.setItem(slot, ItemStack.EMPTY);
                }
            }
        }
    }

    /** Puts one copy in this player's inventory, or drops it at their feet when it is full. */
    public static void give(ServerPlayer player, Item item) {
        ItemStack stack = new ItemStack(item);
        if (!player.getInventory().add(stack)) {
            player.spawnAtLocation(player.level(), stack);
        }
    }
}
