package io.github.luneto10.machiavillager.domain.lines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class LineSituationTest {

    @Test
    void pick_debtorOutranksDespised_despisedOutranksRain_rainOutranksNight() {
        assertEquals(LineSituation.DEBTOR_NEAR, LineSituation.pick(true, false, false, true, true, true));
        assertEquals(LineSituation.DEBTOR_NEAR, LineSituation.pick(true, false, false, false, false, false));
        assertEquals(LineSituation.DESPISED_NEAR, LineSituation.pick(false, false, false, true, true, true));
        assertEquals(LineSituation.DESPISED_NEAR, LineSituation.pick(false, false, false, true, false, false));
        assertEquals(LineSituation.RAIN, LineSituation.pick(false, false, false, false, true, true));
        assertEquals(LineSituation.RAIN, LineSituation.pick(false, false, false, false, true, false));
        assertEquals(LineSituation.NIGHT, LineSituation.pick(false, false, false, false, false, true));
        assertEquals(LineSituation.NONE, LineSituation.pick(false, false, false, false, false, false));
    }

    @Test
    void wire_isLowercaseName_exceptNoneWhichHasNone() {
        assertEquals(Optional.of("night"), LineSituation.NIGHT.wire());
        assertEquals(Optional.of("rain"), LineSituation.RAIN.wire());
        assertEquals(Optional.of("despised_near"), LineSituation.DESPISED_NEAR.wire());
        assertEquals(Optional.of("debtor_near"), LineSituation.DEBTOR_NEAR.wire());
        assertTrue(LineSituation.NONE.wire().isEmpty());
    }

    @Test
    void fromWire_roundTrips_andRefusesNoneUnknownAndNull() {
        for (LineSituation situation : LineSituation.values()) {
            if (situation != LineSituation.NONE) {
                assertEquals(Optional.of(situation), LineSituation.fromWire(situation.wire().orElseThrow()));
            }
        }
        assertTrue(LineSituation.fromWire("none").isEmpty());
        assertTrue(LineSituation.fromWire("Rain").isEmpty());
        assertTrue(LineSituation.fromWire(null).isEmpty());
    }
}
