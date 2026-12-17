package io.github.luneto10.machiavillager.domain.perception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class RecipeTextTest {
    private static final List<String> PICKAXE = List.of("diamond", "diamond", "diamond", "stick", "stick");

    @Test
    void describe_countsEachIngredientAndNamesTheStation() {
        assertEquals("recipe diamond_pickaxe: 3 diamond + 2 stick (crafting table)",
                RecipeText.describe("diamond_pickaxe", List.of(new RecipeText.Option("crafting_table", PICKAXE))));
    }

    @Test
    void describe_saysNoRecipeWhenNoneMakesTheItem() {
        assertEquals("no recipe for iron_ingot", RecipeText.describe("iron_ingot", List.of()));
    }

    @Test
    void describe_wordsAFurnaceRecipeWithItsOneIngredient() {
        RecipeText.Option smelt = new RecipeText.Option("furnace", List.of("raw_iron"));

        assertEquals("recipe iron_ingot: 1 raw_iron (furnace)", RecipeText.describe("iron_ingot", List.of(smelt)));
    }

    @Test
    void describe_showsAtMostTwoRecipesEachWithItsOwnStation() {
        RecipeText.Option first = new RecipeText.Option("crafting_table", List.of("iron_ingot", "stick"));
        RecipeText.Option second = new RecipeText.Option("blast_furnace", List.of("iron_ingot", "iron_ingot"));
        RecipeText.Option third = new RecipeText.Option("crafting_table", List.of("gold_ingot"));

        assertEquals("recipe x: 1 iron_ingot + 1 stick (crafting table) | 2 iron_ingot (blast furnace)",
                RecipeText.describe("x", List.of(first, second, third)));
    }

    @Test
    void describe_keepsATagIngredientByItsIdAsItIs() {
        RecipeText.Option chest = new RecipeText.Option("crafting_table", List.of("#planks", "#planks"));

        assertEquals("recipe chest: 2 #planks (crafting table)", RecipeText.describe("chest", List.of(chest)));
    }
}
