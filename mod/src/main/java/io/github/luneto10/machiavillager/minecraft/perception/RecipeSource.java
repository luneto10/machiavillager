package io.github.luneto10.machiavillager.minecraft.perception;

import io.github.luneto10.machiavillager.domain.perception.Facts;
import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import io.github.luneto10.machiavillager.domain.perception.QueryKind;
import io.github.luneto10.machiavillager.domain.perception.RecipeText;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;

/**
 * The real crafting recipes for one item, read from the server's recipe manager. Only crafting recipes are answered:
 * the station comes from each recipe's display. Server thread only.
 */
final class RecipeSource implements FactSource {
    // Item ids are lowercase with digits and underscores; anything else cannot name an item.
    private static final Pattern ITEM_ID = Pattern.compile("[a-z0-9_]+");
    // A station the display names by a tag or an empty slot has no single item to read; the usual one is named.
    private static final String DEFAULT_STATION = "crafting_table";

    @Override
    public QueryKind kind() {
        return QueryKind.RECIPE;
    }

    @Override
    public List<String> answer(Scene scene, QueryItem item) {
        String arg = item.arg();
        if (!ITEM_ID.matcher(arg).matches()) {
            return List.of(Facts.notAnItem(arg));
        }
        Optional<Item> target = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(arg));
        if (target.isEmpty()) {
            return List.of(Facts.notAnItem(arg));
        }
        List<RecipeText.Option> options = new ArrayList<>();
        for (RecipeHolder<?> holder : scene.level().getServer().getRecipeManager().getRecipes()) {
            if (holder.value() instanceof CraftingRecipe crafting) {
                optionFor(crafting, target.get()).ifPresent(options::add);
            }
        }
        return List.of(RecipeText.describe(arg, options));
    }

    // The recipe's option when its display makes the target item; empty when it is impossible or makes another item.
    private static Optional<RecipeText.Option> optionFor(CraftingRecipe recipe, Item target) {
        if (recipe.placementInfo().isImpossibleToPlace()) {
            return Optional.empty();
        }
        for (RecipeDisplay display : recipe.display()) {
            Optional<Shape> shape = shapeOf(display);
            if (shape.isPresent() && itemOf(shape.get().result()).filter(item -> item == target).isPresent()) {
                String station = stationOf(shape.get().station());
                List<String> ingredients = ingredientNames(recipe.placementInfo().ingredients());
                return Optional.of(new RecipeText.Option(station, ingredients));
            }
        }
        return Optional.empty();
    }

    // The result and the station of a crafting display; other display kinds are not crafting recipes.
    private record Shape(SlotDisplay result, SlotDisplay station) {}

    private static Optional<Shape> shapeOf(RecipeDisplay display) {
        return switch (display) {
            case ShapedCraftingRecipeDisplay shaped ->
                    Optional.of(new Shape(shaped.result(), shaped.craftingStation()));
            case ShapelessCraftingRecipeDisplay shapeless ->
                    Optional.of(new Shape(shapeless.result(), shapeless.craftingStation()));
            default -> Optional.empty();
        };
    }

    // The single item a slot shows, for a result or a station; a tag or an empty slot shows none.
    private static Optional<Item> itemOf(SlotDisplay slot) {
        return switch (slot) {
            case SlotDisplay.ItemSlotDisplay single -> Optional.of(single.item().value());
            case SlotDisplay.ItemStackSlotDisplay stack -> Optional.of(stack.stack().item().value());
            default -> Optional.empty();
        };
    }

    private static String stationOf(SlotDisplay station) {
        return itemOf(station).map(RecipeSource::pathOf).orElse(DEFAULT_STATION);
    }

    // One name per filled slot, so "3 diamond" in a pickaxe recipe is three entries.
    // A slot that shows nothing is skipped.
    static List<String> ingredientNames(List<Ingredient> ingredients) {
        return ingredients.stream()
                .map(RecipeSource::ingredientName)
                .flatMap(Optional::stream)
                .toList();
    }

    private static Optional<String> ingredientName(Ingredient ingredient) {
        return switch (ingredient.display()) {
            case SlotDisplay.TagSlotDisplay(HolderSet<Item> items) -> setName(items);
            case SlotDisplay.ItemSlotDisplay single -> Optional.of(pathOf(single.item().value()));
            case SlotDisplay.ItemStackSlotDisplay stack -> Optional.of(pathOf(stack.stack().item().value()));
            default -> Optional.empty();
        };
    }

    // A tag names itself by its id, "#planks"; a plain item set names its one item.
    private static Optional<String> setName(HolderSet<Item> items) {
        if (items instanceof HolderSet.Named<Item> named) {
            return Optional.of("#" + named.key().location().getPath());
        }
        return items.stream().findFirst().map(holder -> pathOf(holder.value()));
    }

    private static String pathOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getPath();
    }
}
