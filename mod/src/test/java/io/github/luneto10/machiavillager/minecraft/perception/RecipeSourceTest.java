package io.github.luneto10.machiavillager.minecraft.perception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RecipeSourceTest {

    // The item registry must exist before an item can be named. The game version is detected first, as the game does.
    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void ingredientNames_namesEachPlainItemOncePerFilledSlot() {
        List<Ingredient> pickaxe = List.of(
                Ingredient.of(Items.DIAMOND), Ingredient.of(Items.DIAMOND), Ingredient.of(Items.DIAMOND),
                Ingredient.of(Items.STICK), Ingredient.of(Items.STICK));

        assertEquals(List.of("diamond", "diamond", "diamond", "stick", "stick"),
                RecipeSource.ingredientNames(pickaxe));
    }
}
