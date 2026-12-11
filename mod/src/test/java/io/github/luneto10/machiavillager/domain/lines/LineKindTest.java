package io.github.luneto10.machiavillager.domain.lines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class LineKindTest {

    @Test
    void usesBand_isFalseOnlyForTheOldThreeKinds() {
        assertFalse(LineKind.BARK.usesBand());
        assertFalse(LineKind.HINT.usesBand());
        assertFalse(LineKind.MUTTER.usesBand());
        for (LineKind kind : LineKind.values()) {
            if (kind != LineKind.BARK && kind != LineKind.HINT && kind != LineKind.MUTTER) {
                assertTrue(kind.usesBand(), kind.toString());
            }
        }
    }

    @Test
    void fromWire_knowsTheNewKindsByTheirLowercaseNames() {
        assertEquals(Optional.of(LineKind.HURT), LineKind.fromWire("hurt"));
        assertEquals(Optional.of(LineKind.TELEPORT), LineKind.fromWire("teleport"));
        assertEquals(Optional.of(LineKind.MEETING_OPENING), LineKind.fromWire("meeting_opening"));
        assertEquals(Optional.of(LineKind.MEETING_CLOSING), LineKind.fromWire("meeting_closing"));
        assertEquals("meeting_village", LineKind.MEETING_VILLAGE.wire());
        assertTrue(LineKind.fromWire("MEETING_OPENING").isEmpty());
    }
}
