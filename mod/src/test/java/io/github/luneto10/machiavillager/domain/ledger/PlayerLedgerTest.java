package io.github.luneto10.machiavillager.domain.ledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.bridge.LedgerFacts;
import org.junit.jupiter.api.Test;

class PlayerLedgerTest {

    @Test
    void eachCountGoesUpByOneAndKeepsTheOthers() {
        PlayerLedger ledger = PlayerLedger.firstMet(4)
                .withKilledHim()
                .withKilledHim()
                .withGift()
                .withRequestDelivered()
                .withRequestFailed()
                .withRequestFailed()
                .withPlayerDeath();

        assertEquals(new PlayerLedger(2, 1, 1, 2, 1, 4, 4), ledger);
    }

    @Test
    void aPlayerSeenOnTheSameDayHasNoDaysAway() {
        LedgerFacts facts = PlayerLedger.firstMet(7).facts(7);

        assertEquals(new LedgerFacts(0, 0, 0, 0, 0, 0, 0), facts);
    }

    @Test
    void theFactsCountDaysSinceTheFirstMeetingAndTheLastSeen() {
        PlayerLedger ledger = PlayerLedger.firstMet(2).leftOn(5);

        assertEquals(new LedgerFacts(0, 0, 0, 0, 0, 7, 4), ledger.facts(9));
    }

    @Test
    void aTwoDayAbsenceIsNotAReturnButAThreeDayOneIs() {
        PlayerLedger ledger = PlayerLedger.firstMet(10);

        assertFalse(ledger.returnsOn(10 + PlayerLedger.ABSENCE_DAYS - 1));
        assertTrue(ledger.returnsOn(10 + PlayerLedger.ABSENCE_DAYS));
    }

    @Test
    void theAbsenceThresholdIsThreeDays() {
        assertEquals(3, PlayerLedger.ABSENCE_DAYS);
    }

    @Test
    void aGameDayIsTwentyFourThousandTicks() {
        assertEquals(0, PlayerLedger.dayOf(23_999L));
        assertEquals(1, PlayerLedger.dayOf(24_000L));
        assertEquals(3, PlayerLedger.dayOf(3 * 24_000L + 5L));
    }
}
