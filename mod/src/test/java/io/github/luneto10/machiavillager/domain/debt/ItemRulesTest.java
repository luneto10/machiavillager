package io.github.luneto10.machiavillager.domain.debt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.bridge.Reason;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ItemRulesTest {

    @ParameterizedTest
    @CsvSource({
        "SEEDS, BASICS", "PARTNER, BASICS", "PROPOSAL, PROPOSAL", "REGIME, REGIME", "WAR, WAR"
    })
    void eachPhaseReachesItsTier(Phase phase, ItemRules.Tier tier) {
        assertEquals(tier, ItemRules.tierOf(phase));
    }

    @ParameterizedTest
    @ValueSource(strings = {"minecraft:bread", "minecraft:iron_ingot", "minecraft:oak_log"})
    void basicsAreAskedFromTheStart(String item) {
        assertEquals(Optional.empty(), ItemRules.refusal(item, 64, Phase.SEEDS));
    }

    @Test
    void aTierItemIsRefusedBeforeItsPhase() {
        assertEquals(Optional.of(Reason.ITEM_NOT_IN_PHASE), ItemRules.refusal("minecraft:emerald", 4, Phase.SEEDS));
        assertEquals(Optional.of(Reason.ITEM_NOT_IN_PHASE), ItemRules.refusal("minecraft:diamond_sword", 1, Phase.PROPOSAL));
        assertEquals(Optional.empty(), ItemRules.refusal("minecraft:emerald", 4, Phase.PROPOSAL));
        assertEquals(Optional.empty(), ItemRules.refusal("minecraft:diamond_sword", 2, Phase.WAR));
    }

    @Test
    void theBudgetCapsOneRequestPerTier() {
        assertEquals(Optional.empty(), ItemRules.refusal("minecraft:bread", 64, Phase.SEEDS));
        assertEquals(Optional.of(Reason.AMOUNT_OVER_BUDGET), ItemRules.refusal("minecraft:emerald", 17, Phase.PROPOSAL));
        assertEquals(Optional.of(Reason.AMOUNT_OVER_BUDGET), ItemRules.refusal("minecraft:diamond", 5, Phase.PROPOSAL));
        assertEquals(Optional.of(Reason.AMOUNT_OVER_BUDGET), ItemRules.refusal("minecraft:netherite_ingot", 3, Phase.WAR));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "minecraft:command_block", "minecraft:barrier", "minecraft:bedrock", "minecraft:debug_stick",
        "minecraft:knowledge_book", "minecraft:totem_of_undying", "minecraft:nether_star", "minecraft:dragon_egg",
        "minecraft:pig_spawn_egg"
    })
    void aBlacklistedItemIsNeverAskedFor(String item) {
        assertEquals(Optional.of(Reason.FORBIDDEN_ITEM), ItemRules.refusal(item, 1, Phase.WAR));
    }

    @Test
    void aMalformedIdIsUnknown() {
        assertEquals(Optional.of(Reason.UNKNOWN_ITEM), ItemRules.refusal("bread", 1, Phase.WAR));
        assertEquals(Optional.of(Reason.UNKNOWN_ITEM), ItemRules.refusal("Minecraft:Bread", 1, Phase.WAR));
    }

    @Test
    void anUnlistedValidItemIsProposalTierWithTheMidBudget() {
        assertEquals(ItemRules.UNLISTED, ItemRules.listingOf("minecraft:cake"));
        assertEquals(Optional.of(Reason.ITEM_NOT_IN_PHASE), ItemRules.refusal("minecraft:cake", 1, Phase.SEEDS));
        assertEquals(Optional.empty(), ItemRules.refusal("minecraft:cake", 16, Phase.PROPOSAL));
        assertEquals(Optional.of(Reason.AMOUNT_OVER_BUDGET), ItemRules.refusal("minecraft:cake", 17, Phase.PROPOSAL));
    }

    @Test
    void aSavedBareNameMapsToItsVanillaId() {
        assertEquals("minecraft:bread", ItemRules.fromSaved("bread"));
        assertEquals("minecraft:iron_ingot", ItemRules.fromSaved("iron_ingot"));
        assertEquals("mymod:ruby", ItemRules.fromSaved("mymod:ruby"));
    }

    @Test
    void theWordsComeFromTheId() {
        assertEquals("diamond sword", ItemRules.words("minecraft:diamond_sword"));
    }

    @Test
    void theBlacklistIsCheckedBeforeTheTier() {
        assertTrue(ItemRules.isBlacklisted("minecraft:elytra"));
        assertEquals(Optional.of(Reason.FORBIDDEN_ITEM), ItemRules.refusal("minecraft:elytra", 1, Phase.SEEDS));
    }
}
