package io.github.luneto10.machiavillager.domain.perception;

import java.util.ArrayList;
import java.util.List;

/**
 * Words one player as a single fact: health, hunger, what he holds and what he looks at. Pure Java: the reading
 * from the game arrives as a plain snapshot.
 */
public final class PlayerText {
    private static final int MAX_FOOD = 20;
    // At or below these the model should react: the player is close to dying, or close to starving.
    private static final int LOW_HEALTH = 6;
    private static final int STARVING_FOOD = 6;

    private PlayerText() {}

    /**
     * One player as the game reads him. A blank look target means nothing is in reach.
     *
     * @param name the player's name
     * @param health whole health points now
     * @param maxHealth whole health points at most
     * @param food hunger points now, out of 20
     * @param heldItem the item in his main hand, as its id path; ignored when he holds nothing
     * @param lookingAt the block he looks at, as its id path; blank when nothing is in reach
     * @param hasHeldItem whether his main hand holds anything
     */
    public record Snapshot(
            String name,
            int health,
            int maxHealth,
            int food,
            String heldItem,
            String lookingAt,
            boolean hasHeldItem) {}

    /** The one fact for this player, cut to the schema's length. */
    public static List<String> describe(Snapshot player) {
        List<String> parts = new ArrayList<>();
        parts.add("health " + player.health() + "/" + player.maxHealth());
        parts.add("hunger " + player.food() + "/" + MAX_FOOD);
        parts.add(player.hasHeldItem() ? "holding " + player.heldItem() : "holding nothing");

        if (player.lookingAt() != null && !player.lookingAt().isBlank()) {
            parts.add("looking at " + player.lookingAt());
        }
        if (player.health() <= LOW_HEALTH) {
            parts.add("low health");
        }
        if (player.food() <= STARVING_FOOD) {
            parts.add("starving");
        }
        return List.of(Facts.fit(player.name() + ": " + String.join(", ", parts)));
    }
}
