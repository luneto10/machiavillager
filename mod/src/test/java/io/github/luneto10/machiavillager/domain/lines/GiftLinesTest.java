package io.github.luneto10.machiavillager.domain.lines;

import static org.junit.jupiter.api.Assertions.assertFalse;

import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import java.util.Random;
import org.junit.jupiter.api.Test;

class GiftLinesTest {
    private static final int DRAWS = 50;

    @Test
    void acceptedLine_isNeverEmpty_atFriendlyAndGrudgingAffinity() {
        Random random = new Random(7);
        for (int i = 0; i < DRAWS; i++) {
            assertFalse(GiftLines.accepted(Relationships.DEFAULT_AFFINITY, random).isBlank());
            assertFalse(GiftLines.accepted(0, random).isBlank());
        }
    }

    @Test
    void refusedLine_isNeverEmpty() {
        Random random = new Random(7);
        for (int i = 0; i < DRAWS; i++) {
            assertFalse(GiftLines.refused(random).isBlank());
        }
    }
}
