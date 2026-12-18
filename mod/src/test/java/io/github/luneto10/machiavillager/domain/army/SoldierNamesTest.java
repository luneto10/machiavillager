package io.github.luneto10.machiavillager.domain.army;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SoldierNamesTest {
    @Test
    void aNameOfOneToTwentyFourCharactersIsValid() {
        assertTrue(SoldierNames.valid("Brutus Cornbreaker"));
        assertTrue(SoldierNames.valid("x".repeat(SoldierNames.MAX_LENGTH)));
    }

    @Test
    void emptyBlankTooLongOrControlCharactersAreNot() {
        assertFalse(SoldierNames.valid(null));
        assertFalse(SoldierNames.valid("   "));
        assertFalse(SoldierNames.valid("x".repeat(SoldierNames.MAX_LENGTH + 1)));
        assertFalse(SoldierNames.valid("Bru\ntus"));
    }
}
