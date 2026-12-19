package io.github.luneto10.machiavillager.minecraft;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.world.item.CreativeModeTabs;
import io.github.luneto10.machiavillager.Machiavillager;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;

/** The items of the mod. Each new one is one line here, one model and one texture. */
public final class ModItems {
    /** The token of power. Who rules is saved in the story: the item only shows it. */
    public static final Item SCEPTER = register(
            "scepter",
            properties -> properties
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
                    .component(
                            DataComponents.LORE,
                            new ItemLore(List.of(Component.translatable("item.machiavillager.scepter.lore")))));

    private ModItems() {}

    /** Loads the class, which registers the items. Call once at mod start. */
    public static void register() {
        // Creative players find the Scepter in the tools tab; survival players only get it from a coup.
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(tab -> tab.accept(SCEPTER));
    }

    private static Item register(String name, UnaryOperator<Item.Properties> properties) {
        ResourceKey<Item> key =
                ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Machiavillager.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(properties.apply(new Item.Properties()).setId(key)));
    }
}
