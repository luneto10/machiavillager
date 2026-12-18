package io.github.luneto10.machiavillager.domain.lines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class LineReturnedSituationTest {

    @Test
    void aReturnedPlayerOutranksADespisedOneButNotADebtorOrARequest() {
        assertEquals(LineSituation.RETURNED_NEAR, LineSituation.pick(false, false, false, true, true, true, true));
        assertEquals(LineSituation.DEBTOR_NEAR, LineSituation.pick(true, false, false, true, true, true, true));
        assertEquals(LineSituation.FAILED_REQUEST_NEAR, LineSituation.pick(false, true, false, true, true, true, true));
        assertEquals(LineSituation.DELIVERED_REQUEST_NEAR, LineSituation.pick(false, false, true, true, true, true, true));
    }

    @Test
    void theSixArgumentPickStillMeansNobodyReturned() {
        assertEquals(LineSituation.DESPISED_NEAR, LineSituation.pick(false, false, false, true, false, false));
    }

    @Test
    void theReturnedSituationCarriesItsWireNameAndNamesThePlayer() {
        assertEquals(Optional.of("returned_near"), LineSituation.RETURNED_NEAR.wire());
        assertEquals(Optional.of(LineSituation.RETURNED_NEAR), LineSituation.fromWire("returned_near"));
        assertTrue(LineSituation.RETURNED_NEAR.namesPlayer());
    }
}
