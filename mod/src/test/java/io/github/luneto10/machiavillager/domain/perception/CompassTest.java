package io.github.luneto10.machiavillager.domain.perception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CompassTest {

    @Test
    void direction_readsEastAsPositiveX() {
        assertEquals("E", Compass.direction(0, 0, 10, 0));
    }

    @Test
    void direction_readsSouthAsPositiveZ() {
        assertEquals("S", Compass.direction(0, 0, 0, 10));
    }

    @Test
    void direction_readsNorthAsNegativeZ() {
        assertEquals("N", Compass.direction(0, 0, 0, -10));
    }

    @Test
    void direction_readsWestAsNegativeX() {
        assertEquals("W", Compass.direction(0, 0, -10, 0));
    }

    @Test
    void direction_readsEveryDiagonal() {
        assertEquals("NE", Compass.direction(0, 0, 10, -10));
        assertEquals("SE", Compass.direction(0, 0, 10, 10));
        assertEquals("SW", Compass.direction(0, 0, -10, 10));
        assertEquals("NW", Compass.direction(0, 0, -10, -10));
    }

    @Test
    void direction_saysHereForTheSamePoint() {
        assertEquals("here", Compass.direction(5, 5, 5, 5));
    }

    @Test
    void describe_putsCoordinatesDistanceAndWayInOneFact() {
        assertEquals("x=-10 z=-10, about 14 blocks NW", Compass.describe(0, 0, -10, -10));
    }

    @Test
    void describe_zeroDistanceSaysZeroBlocksHere() {
        assertEquals("x=0 z=0, about 0 blocks here", Compass.describe(0, 0, 0, 0));
    }
}
