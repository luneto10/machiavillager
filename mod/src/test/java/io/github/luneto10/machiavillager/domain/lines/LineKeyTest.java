package io.github.luneto10.machiavillager.domain.lines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.Wire;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LineKeyTest {

    @Test
    void id_isLowercaseKindPhaseMood_andRoundTrips() {
        LineKey key = new LineKey(LineKind.HINT, Phase.SEEDS, Mood.BORED, AffinityBand.NONE, LineSituation.NONE);

        assertEquals("hint:seeds:bored", key.id());
        assertEquals(Optional.of(key), LineKey.fromId(key.id()));
    }

    @Test
    void fromId_refusesWrongShapeUnknownParts_andNull() {
        assertTrue(LineKey.fromId("hint:seeds").isEmpty());
        assertTrue(LineKey.fromId("hint:seeds:").isEmpty());
        assertTrue(LineKey.fromId("shout:seeds:bored").isEmpty());
        assertTrue(LineKey.fromId("hint:nowhere:bored").isEmpty());
        assertTrue(LineKey.fromId("hint:seeds:angry").isEmpty());
        assertTrue(LineKey.fromId(null).isEmpty());
    }

    @Test
    void lineKind_wireRoundTrips_andRefusesUnknownNames() {
        for (LineKind kind : LineKind.values()) {
            assertEquals(Optional.of(kind), Wire.parse(LineKind.class, Wire.name(kind)));
        }
        assertTrue(Wire.parse(LineKind.class, "Bark").isEmpty());
        assertTrue(Wire.parse(LineKind.class, null).isEmpty());
    }

    @Test
    void constructor_refusesNullPart() {
        assertThrows(NullPointerException.class, () -> new LineKey(null, Phase.PARTNER, Mood.CALM, AffinityBand.NONE, LineSituation.NONE));
    }

    @Test
    void threePartIds_stillParse_withNoBand() {
        assertEquals(
                Optional.of(new LineKey(LineKind.MUTTER, Phase.SEEDS, Mood.BORED, AffinityBand.NONE, LineSituation.NONE)),
                LineKey.fromId("mutter:seeds:bored"));
    }

    @Test
    void bandedKey_idHasFourParts_andRoundTrips() {
        LineKey key = new LineKey(LineKind.HURT, Phase.SEEDS, Mood.CALM, AffinityBand.DESPISED, LineSituation.NONE);

        assertEquals("hurt:seeds:calm:despised", key.id());
        assertEquals(Optional.of(key), LineKey.fromId(key.id()));
    }

    @Test
    void fromId_refusesUnknownBand_andNoneAsAWireName() {
        assertTrue(LineKey.fromId("hurt:seeds:calm:cheerful").isEmpty());
        assertTrue(LineKey.fromId("hurt:seeds:calm:none").isEmpty());
        assertTrue(LineKey.fromId("hurt:seeds:calm:").isEmpty());
    }

    @Test
    void situationKey_idEndsWithTheSituation_andRoundTrips() {
        LineKey key = new LineKey(LineKind.MUTTER, Phase.SEEDS, Mood.CALM, AffinityBand.NONE, LineSituation.RAIN);

        assertEquals("mutter:seeds:calm:rain", key.id());
        assertEquals(Optional.of(key), LineKey.fromId(key.id()));
    }

    @Test
    void situationNone_keepsTheOldIdShape() {
        LineKey key = new LineKey(LineKind.MUTTER, Phase.SEEDS, Mood.CALM, AffinityBand.NONE, LineSituation.NONE);

        assertEquals("mutter:seeds:calm", key.id());
    }

    @Test
    void fourthPart_isEitherABandOrASituation_andNeverBoth() {
        // The same spelling space: a band name reads as a band, a situation name reads as a situation.
        LineKey banded = new LineKey(LineKind.MUTTER, Phase.SEEDS, Mood.CALM, AffinityBand.DESPISED, LineSituation.NONE);
        LineKey situated =
                new LineKey(LineKind.MUTTER, Phase.SEEDS, Mood.CALM, AffinityBand.NONE, LineSituation.DESPISED_NEAR);

        assertEquals(Optional.of(banded), LineKey.fromId("mutter:seeds:calm:despised"));
        assertEquals(Optional.of(situated), LineKey.fromId("mutter:seeds:calm:despised_near"));
    }

    @Test
    void fromId_refusesFiveParts_andAnUnknownSituation() {
        assertTrue(LineKey.fromId("mutter:seeds:calm:despised:rain").isEmpty());
        assertTrue(LineKey.fromId("mutter:seeds:calm:none").isEmpty());
        assertTrue(LineKey.fromId("mutter:seeds:calm:dusk").isEmpty());
    }
}
