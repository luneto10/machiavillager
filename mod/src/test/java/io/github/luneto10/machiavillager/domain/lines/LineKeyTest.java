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
        LineKey key = new LineKey(LineKind.HINT, Phase.SEEDS, Mood.BORED, AffinityBand.NONE);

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
        assertThrows(NullPointerException.class, () -> new LineKey(null, Phase.PARTNER, Mood.CALM, AffinityBand.NONE));
    }

    @Test
    void threePartIds_stillParse_withNoBand() {
        assertEquals(
                Optional.of(new LineKey(LineKind.MUTTER, Phase.SEEDS, Mood.BORED, AffinityBand.NONE)),
                LineKey.fromId("mutter:seeds:bored"));
    }

    @Test
    void bandedKey_idHasFourParts_andRoundTrips() {
        LineKey key = new LineKey(LineKind.HURT, Phase.SEEDS, Mood.CALM, AffinityBand.DESPISED);

        assertEquals("hurt:seeds:calm:despised", key.id());
        assertEquals(Optional.of(key), LineKey.fromId(key.id()));
    }

    @Test
    void fromId_refusesUnknownBand_andNoneAsAWireName() {
        assertTrue(LineKey.fromId("hurt:seeds:calm:cheerful").isEmpty());
        assertTrue(LineKey.fromId("hurt:seeds:calm:none").isEmpty());
        assertTrue(LineKey.fromId("hurt:seeds:calm:").isEmpty());
    }
}
