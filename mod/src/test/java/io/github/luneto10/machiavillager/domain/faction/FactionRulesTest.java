package io.github.luneto10.machiavillager.domain.faction;

import static io.github.luneto10.machiavillager.domain.faction.FactionRules.Reaction.CHASE;
import static io.github.luneto10.machiavillager.domain.faction.FactionRules.Reaction.IGNORE;
import static io.github.luneto10.machiavillager.domain.faction.FactionRules.Reaction.WARN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FactionRulesTest {
    @Test
    void onlyTheHarderRanksChaseAndOnlyInWarAndOnlyClose() {
        assertEquals(CHASE, FactionRules.reaction(Faction.RESISTANCE, Phase.WAR, Rank.OFFICER, 5));
        assertEquals(CHASE, FactionRules.reaction(Faction.RESISTANCE, Phase.WAR, Rank.SECRET_POLICE, 5));
        assertEquals(WARN, FactionRules.reaction(Faction.RESISTANCE, Phase.WAR, Rank.SOLDIER, 5));
        assertEquals(WARN, FactionRules.reaction(Faction.RESISTANCE, Phase.REGIME, Rank.OFFICER, 5));
        // Farther than the chase range, the chase is over and he only warns.
        assertEquals(WARN, FactionRules.reaction(Faction.RESISTANCE, Phase.WAR, Rank.OFFICER, 10));
        assertEquals(IGNORE, FactionRules.reaction(Faction.RESISTANCE, Phase.WAR, Rank.OFFICER, 20));
    }

    @Test
    void workersNeutralsAndLoyalsAreLeftAlone() {
        assertEquals(IGNORE, FactionRules.reaction(Faction.RESISTANCE, Phase.WAR, Rank.WORKER, 2));
        assertEquals(IGNORE, FactionRules.reaction(Faction.NEUTRAL, Phase.WAR, Rank.OFFICER, 2));
        assertEquals(IGNORE, FactionRules.reaction(Faction.LOYAL, Phase.WAR, Rank.OFFICER, 2));
        assertEquals(IGNORE, FactionRules.reaction(Faction.RESISTANCE, Phase.PROPOSAL, Rank.OFFICER, 2));
    }

    @Test
    void aSoldierGivesUpAfterALongChaseOrWhenThePlayerRunsAway() {
        assertEquals(false, FactionRules.givesUp(50, 4));
        assertEquals(true, FactionRules.givesUp(FactionRules.MAX_CHASE_TICKS, 2));
        assertEquals(true, FactionRules.givesUp(50, FactionRules.GIVE_UP_RANGE + 1));
    }

    @Test
    void aSoldierChasesOnlyAfterTheGraceAndNeverInAPile() {
        assertFalse(FactionRules.mayChase(FactionRules.GRACE_TICKS - 1, 0));
        assertTrue(FactionRules.mayChase(FactionRules.GRACE_TICKS, 0));
        assertTrue(FactionRules.mayChase(FactionRules.GRACE_TICKS, FactionRules.MAX_CHASERS - 1));
        assertFalse(FactionRules.mayChase(FactionRules.GRACE_TICKS, FactionRules.MAX_CHASERS));
    }

    @Test
    void aNeutralPlayerIsJudgedByTheirStanceAndATakenSideCountsFirst() {
        assertEquals(Faction.LOYAL, FactionRules.standing(Faction.NEUTRAL, Stance.ALLY));
        assertEquals(Faction.RESISTANCE, FactionRules.standing(Faction.NEUTRAL, Stance.DISSIDENT));
        assertEquals(Faction.NEUTRAL, FactionRules.standing(Faction.NEUTRAL, Stance.UNDECIDED));
        assertEquals(Faction.RESISTANCE, FactionRules.standing(Faction.RESISTANCE, Stance.ALLY));
        // A Loyal player who answered against his plan is a traitor, so they stand as the enemy.
        assertEquals(Faction.RESISTANCE, FactionRules.standing(Faction.LOYAL, Stance.DISSIDENT));
        assertEquals(Faction.LOYAL, FactionRules.standing(Faction.LOYAL, Stance.UNDECIDED));
    }

    @Test
    void aSideImpliesAStanceExceptNeutral() {
        assertEquals(java.util.Optional.of(Stance.ALLY), FactionRules.stanceFor(Faction.LOYAL));
        assertEquals(java.util.Optional.of(Stance.DISSIDENT), FactionRules.stanceFor(Faction.RESISTANCE));
        assertEquals(java.util.Optional.empty(), FactionRules.stanceFor(Faction.NEUTRAL));
    }

    @Test
    void aFactionIsFoundBySavedName() {
        assertEquals(Optional.of(Faction.LOYAL), Faction.fromId("loyal"));
        assertEquals(Optional.empty(), Faction.fromId("rebel"));
    }
}
