package io.github.luneto10.machiavillager.domain;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class IdsTest {

    @Test
    void random_isThePrefixPlusSixteenHexDigits() {
        assertTrue(Ids.random("evt_").matches("evt_[0-9a-f]{16}"));
        assertTrue(Ids.random("meet_").matches("meet_[0-9a-f]{16}"));
    }

    @Test
    void random_differsEachTime() {
        assertNotEquals(Ids.random("evt_"), Ids.random("evt_"));
    }
}
