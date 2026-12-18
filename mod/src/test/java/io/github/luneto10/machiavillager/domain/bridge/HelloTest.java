package io.github.luneto10.machiavillager.domain.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.luneto10.machiavillager.domain.WorldId;
import org.junit.jupiter.api.Test;

class HelloTest {

    @Test
    void keepsAWorldThatFits() {
        assertEquals("New World-1", new Hello("0.1.0", "New World-1", "en", "mild").world());
    }

    @Test
    void turnsAnEmptyWorldIntoNull() {
        assertNull(new Hello("0.1.0", "", "en", "mild").world());
    }

    @Test
    void keepsANullWorldNull() {
        assertNull(new Hello("0.1.0", null, "en", "mild").world());
    }

    @Test
    void cutsAWorldLongerThanTheSchemaLimit() {
        String world = new Hello("0.1.0", "w".repeat(250), "en", "mild").world();

        assertEquals(WorldId.MAX_LENGTH, world.length());
    }
}
