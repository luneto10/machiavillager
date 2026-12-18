package io.github.luneto10.machiavillager.domain.army;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import io.github.luneto10.machiavillager.domain.story.Phase;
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

    @Test
    void rankGrowsInHealthAndDamageAndNoSoldierOutlivesTheMachiavillager() {
        assertTrue(Rank.WORKER.maxHealth() < Rank.SOLDIER.maxHealth());
        assertTrue(Rank.SOLDIER.maxHealth() < Rank.SECRET_POLICE.maxHealth());
        assertTrue(Rank.SECRET_POLICE.maxHealth() < Rank.OFFICER.maxHealth());
        assertTrue(Rank.SOLDIER.attackDamage() < Rank.OFFICER.attackDamage());
    }

    @Test
    void heConscriptsOnlyInTheRegimeAndInWarAndFasterInWar() {
        assertEquals(0, ArmyRules.reinforcementInterval(Phase.PROPOSAL));
        assertTrue(ArmyRules.reinforcementInterval(Phase.WAR) < ArmyRules.reinforcementInterval(Phase.REGIME));
        assertTrue(ArmyRules.reinforcementInterval(Phase.REGIME) > 0);
    }

    @Test
    void conscriptsAreSoldiersExceptSomeHarderOnesInWar() {
        assertEquals(Rank.SOLDIER, ArmyRules.conscriptRank(Phase.REGIME, 0));
        assertEquals(Rank.OFFICER, ArmyRules.conscriptRank(Phase.WAR, 2));
        assertEquals(Rank.SECRET_POLICE, ArmyRules.conscriptRank(Phase.WAR, 10));
        assertEquals(Rank.SOLDIER, ArmyRules.conscriptRank(Phase.WAR, 50));
    }
}
