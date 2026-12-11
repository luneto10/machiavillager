package io.github.luneto10.machiavillager.domain.lines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class AffinityBandTest {

    @Test
    void of_switchesBandsAtTheBackendEdges() {
        assertEquals(AffinityBand.DESPISED, AffinityBand.of(19));
        assertEquals(AffinityBand.DISTRUSTED, AffinityBand.of(20));
        assertEquals(AffinityBand.DISTRUSTED, AffinityBand.of(39));
        assertEquals(AffinityBand.NEUTRAL, AffinityBand.of(40));
        assertEquals(AffinityBand.NEUTRAL, AffinityBand.of(59));
        assertEquals(AffinityBand.LIKED, AffinityBand.of(60));
        assertEquals(AffinityBand.LIKED, AffinityBand.of(79));
        assertEquals(AffinityBand.ADORED, AffinityBand.of(80));
    }

    @Test
    void of_coversTheEndsOfTheScale() {
        assertEquals(AffinityBand.DESPISED, AffinityBand.of(0));
        assertEquals(AffinityBand.ADORED, AffinityBand.of(100));
    }

    @Test
    void wire_isLowercaseName_exceptNoneWhichHasNone() {
        assertEquals(Optional.of("despised"), AffinityBand.DESPISED.wire());
        assertEquals(Optional.of("adored"), AffinityBand.ADORED.wire());
        assertTrue(AffinityBand.NONE.wire().isEmpty());
    }

    @Test
    void fromWire_roundTrips_andRefusesNoneUnknownAndNull() {
        for (AffinityBand band : AffinityBand.values()) {
            if (band != AffinityBand.NONE) {
                assertEquals(Optional.of(band), AffinityBand.fromWire(band.wire().orElseThrow()));
            }
        }
        assertTrue(AffinityBand.fromWire("none").isEmpty());
        assertTrue(AffinityBand.fromWire("Liked").isEmpty());
        assertTrue(AffinityBand.fromWire(null).isEmpty());
    }
}
