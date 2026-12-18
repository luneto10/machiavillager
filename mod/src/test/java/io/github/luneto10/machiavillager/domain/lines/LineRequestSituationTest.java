package io.github.luneto10.machiavillager.domain.lines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class LineRequestSituationTest {

    @Test
    void aDebtorOutranksAFailedRequest_AndAFailedRequestOutranksADelivered() {
        assertEquals(LineSituation.DEBTOR_NEAR, LineSituation.pick(true, true, true, true, true, true));
        assertEquals(LineSituation.FAILED_REQUEST_NEAR, LineSituation.pick(false, true, true, true, true, true));
        assertEquals(LineSituation.DELIVERED_REQUEST_NEAR, LineSituation.pick(false, false, true, true, true, true));
    }

    @Test
    void theRequestSituationsCarryTheirWireNames() {
        assertEquals(Optional.of("failed_request_near"), LineSituation.FAILED_REQUEST_NEAR.wire());
        assertEquals(Optional.of("delivered_request_near"), LineSituation.DELIVERED_REQUEST_NEAR.wire());
        assertEquals(Optional.of(LineSituation.FAILED_REQUEST_NEAR), LineSituation.fromWire("failed_request_near"));
    }

    @Test
    void onlyTheNamedSituationsRequireThePlayerInTheLine() {
        assertTrue(LineSituation.FAILED_REQUEST_NEAR.namesPlayer());
        assertTrue(LineSituation.DELIVERED_REQUEST_NEAR.namesPlayer());
        assertTrue(LineSituation.DEBTOR_NEAR.namesPlayer());
        assertFalse(LineSituation.DESPISED_NEAR.namesPlayer());
        assertFalse(LineSituation.RAIN.namesPlayer());
    }

    @Test
    void aFailedRequestMutterMustNameThePlayer() {
        assertTrue(LineRules.isValidLineFor(LineKind.MUTTER, LineSituation.FAILED_REQUEST_NEAR,
                "{player}, you let me down with the bread."));
        assertFalse(LineRules.isValidLineFor(LineKind.MUTTER, LineSituation.FAILED_REQUEST_NEAR,
                "You let me down with the bread."));
    }
}
