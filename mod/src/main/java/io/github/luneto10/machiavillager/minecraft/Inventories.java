package io.github.luneto10.machiavillager.minecraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** What the army takes out of a player's inventory. Server thread only. */
public final class Inventories {
    private Inventories() {}

    /** How many of this item the player carries. */
    public static int count(ServerPlayer player, Item item) {
        Inventory inventory = player.getInventory();
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /** Takes up to this many of the item; returns how many were taken. */
    public static int take(ServerPlayer player, Item item, int amount) {
        Inventory inventory = player.getInventory();
        int left = amount;
        for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                int part = Math.min(left, stack.getCount());
                stack.shrink(part);
                left -= part;
            }
        }
        return amount - left;
    }
}
