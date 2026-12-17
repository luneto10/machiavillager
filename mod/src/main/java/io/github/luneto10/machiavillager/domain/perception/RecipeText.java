package io.github.luneto10.machiavillager.domain.perception;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Words a recipe as one fact: the ingredients counted, the station it is made at, and at most two recipes. Pure
 * Java: the recipes arrive as a station id and one ingredient name per filled slot.
 */
public final class RecipeText {
    // Two recipes are enough to answer; a third would only push the fact toward the length limit.
    private static final int RECIPES_SHOWN = 2;
    private static final String NO_RECIPE = "no crafting recipe for ";

    private RecipeText() {}

    /**
     * One way to make the item.
     *
     * @param station the station's id path, such as crafting_table or blast_furnace
     * @param ingredients one name per filled slot, a tag as {@code #planks}
     */
    public record Option(String station, List<String> ingredients) {}

    /** "recipe diamond_pickaxe: 3 diamond + 2 stick (crafting table)", or "no crafting recipe for ..." when none. */
    public static String describe(String item, List<Option> options) {
        if (options.isEmpty()) {
            return NO_RECIPE + item;
        }
        String shown = options.stream()
                .limit(RECIPES_SHOWN)
                .map(RecipeText::body)
                .collect(Collectors.joining(" | "));
        return "recipe " + item + ": " + shown;
    }

    private static String body(Option option) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String name : option.ingredients()) {
            counts.merge(name, 1, Integer::sum);
        }
        String ingredients = counts.entrySet().stream()
                .map(entry -> entry.getValue() + " " + entry.getKey())
                .collect(Collectors.joining(" + "));
        return ingredients + " (" + option.station().replace('_', ' ') + ")";
    }
}
