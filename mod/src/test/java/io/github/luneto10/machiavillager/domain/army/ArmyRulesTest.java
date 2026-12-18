package io.github.luneto10.machiavillager.domain.army;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class ArmyRulesTest {
    @Test
    void recruitingStopsAtTheCap() {
        assertTrue(ArmyRules.canRecruit(0));
        assertTrue(ArmyRules.canRecruit(ArmyRules.MAX_SOLDIERS - 1));
        assertFalse(ArmyRules.canRecruit(ArmyRules.MAX_SOLDIERS));
    }

    @Test
    void aRankIsFoundBySavedNameAndOnlyWorkersDoNotFight() {
        assertEquals(Optional.of(Rank.SECRET_POLICE), Rank.fromId("secret_police"));
        assertEquals(Optional.empty(), Rank.fromId("general"));
        assertFalse(Rank.WORKER.fights());
        assertTrue(Rank.OFFICER.fights());
    }
}
