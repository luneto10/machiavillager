package io.github.luneto10.machiavillager.minecraft.army;

import io.github.luneto10.machiavillager.domain.army.Rank;
import java.util.Map;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** What each rank wears and carries: workers nothing, then a sword and more armor with each step up. */
final class Loadout {
    private Loadout() {}

    static Map<EquipmentSlot, Item> of(Rank rank) {
        return switch (rank) {
            case WORKER -> Map.of();
            case SOLDIER -> Map.of(
                    EquipmentSlot.MAINHAND, Items.IRON_SWORD,
                    EquipmentSlot.HEAD, Items.IRON_HELMET,
                    EquipmentSlot.CHEST, Items.IRON_CHESTPLATE);
            case SECRET_POLICE -> Map.of(
                    EquipmentSlot.MAINHAND, Items.STONE_SWORD,
                    EquipmentSlot.HEAD, Items.LEATHER_HELMET,
                    EquipmentSlot.CHEST, Items.LEATHER_CHESTPLATE,
                    EquipmentSlot.LEGS, Items.LEATHER_LEGGINGS,
                    EquipmentSlot.FEET, Items.LEATHER_BOOTS);
            case OFFICER -> Map.of(
                    EquipmentSlot.MAINHAND, Items.DIAMOND_SWORD,
                    EquipmentSlot.HEAD, Items.GOLDEN_HELMET,
                    EquipmentSlot.CHEST, Items.IRON_CHESTPLATE,
                    EquipmentSlot.LEGS, Items.IRON_LEGGINGS,
                    EquipmentSlot.FEET, Items.IRON_BOOTS);
        };
    }
}
