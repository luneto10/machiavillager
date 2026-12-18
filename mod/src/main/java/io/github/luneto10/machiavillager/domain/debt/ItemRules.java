package io.github.luneto10.machiavillager.domain.debt;

import io.github.luneto10.machiavillager.domain.bridge.Reason;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * What he may ask a player for: the items he never asks for, the tier each item opens in, and how many of one item
 * a single request may ask. Table driven and pure: the game's registry is checked by the minecraft layer first.
 */
public final class ItemRules {
    private static final Pattern ID_SHAPE = Pattern.compile("^[a-z0-9_.-]+:[a-z0-9_/.-]+$");
    private static final String VANILLA = "minecraft:";
    private static final String SPAWN_EGG_SUFFIX = "_spawn_egg";

    /** The tiers, in the order a story opens them: each phase reaches its own tier and every one before it. */
    public enum Tier { BASICS, PROPOSAL, REGIME, WAR }

    /** The most of one item a single request may ask for. */
    public enum Budget {
        BASIC(64), MID(16), RARE(4), SCARCE(2);

        private final int limit;

        Budget(int limit) {
            this.limit = limit;
        }

        /** The largest amount one request may ask for. */
        public int limit() {
            return limit;
        }
    }

    /** What a listed item is: the tier it opens in and its budget. */
    public record Listing(Tier tier, Budget budget) {}

    /** An item in no table, but valid and not blacklisted: it counts as proposal tier with the mid budget. */
    public static final Listing UNLISTED = new Listing(Tier.PROPOSAL, Budget.MID);

    // Creative-only, admin and dangerous items, and the ones that break the story's end. Never asked for.
    private static final Set<String> BLACKLIST = Set.of(
            VANILLA + "command_block", VANILLA + "chain_command_block", VANILLA + "repeating_command_block",
            VANILLA + "command_block_minecart", VANILLA + "barrier", VANILLA + "bedrock",
            VANILLA + "structure_block", VANILLA + "structure_void", VANILLA + "jigsaw", VANILLA + "debug_stick",
            VANILLA + "light", VANILLA + "knowledge_book", VANILLA + "elytra", VANILLA + "totem_of_undying",
            VANILLA + "beacon", VANILLA + "nether_star", VANILLA + "dragon_egg", VANILLA + "end_portal_frame");

    private static final Map<String, Listing> LISTINGS = listings();

    private ItemRules() {}

    /** The tier a phase reaches: the items of that tier and of the tiers before it may be asked for. */
    public static Tier tierOf(Phase phase) {
        return switch (phase) {
            case PARTNER, SEEDS -> Tier.BASICS;
            case PROPOSAL -> Tier.PROPOSAL;
            case REGIME -> Tier.REGIME;
            case WAR -> Tier.WAR;
        };
    }

    /** The reason he refuses this item and amount in this phase, or empty when he may ask for it. */
    public static Optional<Reason> refusal(String item, int amount, Phase phase) {
        if (!ID_SHAPE.matcher(item).matches()) {
            return Optional.of(Reason.UNKNOWN_ITEM);
        }
        if (isBlacklisted(item)) {
            return Optional.of(Reason.FORBIDDEN_ITEM);
        }
        Listing listing = listingOf(item);
        if (tierOf(phase).compareTo(listing.tier()) < 0) {
            return Optional.of(Reason.ITEM_NOT_IN_PHASE);
        }
        if (amount > listing.budget().limit()) {
            return Optional.of(Reason.AMOUNT_OVER_BUDGET);
        }
        return Optional.empty();
    }

    /** The table entry for an item: its listing, or the unlisted default. */
    public static Listing listingOf(String item) {
        return LISTINGS.getOrDefault(item, UNLISTED);
    }

    /** The English words for an item: the id's path with spaces for the underscores, as the lines say it. */
    public static String words(String item) {
        return item.substring(item.indexOf(':') + 1).replace('_', ' ');
    }

    /** True for an item he never asks for: a blacklisted id, or any spawn egg. */
    public static boolean isBlacklisted(String item) {
        return BLACKLIST.contains(item) || item.endsWith(SPAWN_EGG_SUFFIX);
    }

    /**
     * The id a request saved before namespaced ids was stored under: a bare enum name such as bread is the vanilla
     * item of that name. An id that already has a namespace is kept as it is.
     */
    public static String fromSaved(String saved) {
        return saved.contains(":") ? saved : VANILLA + saved;
    }

    private static Map<String, Listing> listings() {
        Map<String, Listing> table = new HashMap<>();
        listTier(table, Tier.BASICS, Budget.BASIC,
                "bread", "wheat", "carrot", "potato", "apple", "cooked_beef", "coal", "iron_ingot", "copper_ingot",
                "oak_log", "cobblestone", "wool");
        listTier(table, Tier.PROPOSAL, Budget.MID,
                "gold_ingot", "emerald", "redstone", "lapis_lazuli",
                "iron_sword", "iron_pickaxe", "iron_axe", "iron_shovel", "iron_hoe",
                "iron_helmet", "iron_chestplate", "iron_leggings", "iron_boots",
                "stone_sword", "stone_pickaxe", "stone_axe", "stone_shovel", "stone_hoe");
        listTier(table, Tier.PROPOSAL, Budget.RARE, "diamond");
        listTier(table, Tier.REGIME, Budget.MID, "potion", "splash_potion");
        listTier(table, Tier.REGIME, Budget.RARE, "ender_pearl", "ender_eye", "golden_apple", "shulker_shell");
        listTier(table, Tier.REGIME, Budget.SCARCE,
                "diamond_sword", "diamond_pickaxe", "diamond_axe", "diamond_shovel", "diamond_hoe",
                "diamond_helmet", "diamond_chestplate", "diamond_leggings", "diamond_boots");
        listTier(table, Tier.WAR, Budget.SCARCE,
                "netherite_ingot", "netherite_scrap", "netherite_sword", "netherite_pickaxe", "netherite_axe",
                "netherite_shovel", "netherite_hoe", "netherite_helmet", "netherite_chestplate",
                "netherite_leggings", "netherite_boots");
        listTier(table, Tier.WAR, Budget.RARE, "blaze_rod", "ghast_tear", "magma_cream");
        listTier(table, Tier.WAR, Budget.MID, "nether_wart", "blaze_powder", "glowstone_dust", "quartz");
        return Map.copyOf(table);
    }

    private static void listTier(Map<String, Listing> table, Tier tier, Budget budget, String... names) {
        for (String name : names) {
            table.put(VANILLA + name, new Listing(tier, budget));
        }
    }
}
