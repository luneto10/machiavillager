package io.github.luneto10.machiavillager.minecraft.debt;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/** The game's item registry, as the item ids a request names. Server side only. */
public final class DebtItems {
    private DebtItems() {}

    /** True when the id names an item the game has; a malformed id names none. */
    public static boolean exists(String id) {
        Identifier key = Identifier.tryParse(id);
        return key != null && BuiltInRegistries.ITEM.containsKey(key);
    }

    /** The namespaced id of an item, as a request names it. */
    public static String idOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }
}
