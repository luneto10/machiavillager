package io.github.luneto10.machiavillager.domain.informant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;
import org.junit.jupiter.api.Test;

class SuspicionRulesTest {

    @Test
    void aLoyalPlayer_isExposedByTheSecondReportAgainstInARow() {
        Commitment first = SuspicionRules.overheard(Faction.LOYAL, Commitment.initial(), MeetingAnswer.REFUSE, 1);
        Commitment second = SuspicionRules.overheard(Faction.LOYAL, first, MeetingAnswer.REFUSE, 2);

        assertEquals(Stance.ALLY, first.stance());
        assertEquals(Stance.DISSIDENT, second.stance());
    }

    @Test
    void wordsForHim_clearTheCount() {
        Commitment one = SuspicionRules.overheard(Faction.LOYAL, Commitment.initial(), MeetingAnswer.REFUSE, 1);
        Commitment cleared = SuspicionRules.overheard(Faction.LOYAL, one, MeetingAnswer.AGREE, 2);
        Commitment again = SuspicionRules.overheard(Faction.LOYAL, cleared, MeetingAnswer.REFUSE, 3);

        assertEquals(Stance.ALLY, again.stance());
    }

    @Test
    void anyoneNotLoyal_isLeftAsTheyWere() {
        for (Faction standing : new Faction[] {Faction.NEUTRAL, Faction.RESISTANCE}) {
            assertEquals(
                    Commitment.initial(),
                    SuspicionRules.overheard(standing, Commitment.initial(), MeetingAnswer.REFUSE, 1));
        }
    }

    @Test
    void theResistance_isWatchedMostAndTheLoyalLeast() {
        assertTrue(InformantRules.rollSides(Faction.RESISTANCE) < InformantRules.rollSides(Faction.NEUTRAL));
        assertTrue(InformantRules.rollSides(Faction.NEUTRAL) < InformantRules.rollSides(Faction.LOYAL));
    }
}
