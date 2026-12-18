package io.github.luneto10.machiavillager.domain.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FactionRulesTest {
    @Test
    void onlyTheResistanceIsAttackedAndOnlyInWar() {
        assertTrue(FactionRules.soldiersAttack(Faction.RESISTANCE, Phase.WAR));
        assertFalse(FactionRules.soldiersAttack(Faction.RESISTANCE, Phase.REGIME));
        assertFalse(FactionRules.soldiersAttack(Faction.LOYAL, Phase.WAR));
        assertFalse(FactionRules.soldiersAttack(Faction.NEUTRAL, Phase.WAR));
    }

    @Test
    void theResistanceIsWatchedFromTheRegimeOn() {
        assertFalse(FactionRules.watched(Faction.RESISTANCE, Phase.PROPOSAL));
        assertTrue(FactionRules.watched(Faction.RESISTANCE, Phase.REGIME));
        assertFalse(FactionRules.watched(Faction.NEUTRAL, Phase.WAR));
    }

    @Test
    void aFactionIsFoundBySavedName() {
        assertEquals(Optional.of(Faction.LOYAL), Faction.fromId("loyal"));
        assertEquals(Optional.empty(), Faction.fromId("rebel"));
    }
}
