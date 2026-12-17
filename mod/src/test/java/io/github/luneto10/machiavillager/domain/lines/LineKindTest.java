package io.github.luneto10.machiavillager.domain.lines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.Wire;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LineKindTest {

    @Test
    void usesBand_isFalseOnlyForMutter() {
        assertTrue(LineKind.BARK.usesBand());
        assertTrue(LineKind.HINT.usesBand());
        assertFalse(LineKind.MUTTER.usesBand());
        for (LineKind kind : LineKind.values()) {
            if (kind != LineKind.MUTTER) {
                assertTrue(kind.usesBand(), kind.toString());
            }
        }
    }

    @Test
    void usesSituation_isTrueOnlyForMutter() {
        assertTrue(LineKind.MUTTER.usesSituation());
        for (LineKind kind : LineKind.values()) {
            if (kind != LineKind.MUTTER) {
                assertFalse(kind.usesSituation(), kind.toString());
            }
        }
    }

    @Test
    void fromWire_knowsTheNewKindsByTheirLowercaseNames() {
        assertEquals(Optional.of(LineKind.HURT), Wire.parse(LineKind.class, "hurt"));
        assertEquals(Optional.of(LineKind.TELEPORT), Wire.parse(LineKind.class, "teleport"));
        assertEquals(Optional.of(LineKind.MEETING_OPENING), Wire.parse(LineKind.class, "meeting_opening"));
        assertEquals(Optional.of(LineKind.MEETING_CLOSING), Wire.parse(LineKind.class, "meeting_closing"));
        assertEquals(Optional.of(LineKind.MEETING_RUDE), Wire.parse(LineKind.class, "meeting_rude"));
        assertEquals("meeting_rude", Wire.name(LineKind.MEETING_RUDE));
        assertEquals("meeting_village", Wire.name(LineKind.MEETING_VILLAGE));
        assertTrue(Wire.parse(LineKind.class, "MEETING_OPENING").isEmpty());
    }
}
