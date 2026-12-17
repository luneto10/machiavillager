package io.github.luneto10.machiavillager.domain.perception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.perception.PlayerText.Snapshot;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlayerTextTest {

    private static Snapshot healthy() {
        return new Snapshot("Luciano", 14, 20, 12, "iron_sword", "stone", true);
    }

    @Test
    void describe_putsTheWholePlayerOnOneFact() {
        assertEquals(List.of("Luciano: health 14/20, hunger 12/20, holding iron_sword, looking at stone"),
                PlayerText.describe(healthy()));
    }

    @Test
    void describe_saysHoldingNothingWhenTheHandIsEmpty() {
        Snapshot empty = new Snapshot("Luciano", 20, 20, 20, "", "", false);

        assertEquals(List.of("Luciano: health 20/20, hunger 20/20, holding nothing"),
                PlayerText.describe(empty));
    }

    @Test
    void describe_omitsTheLookPartWhenNothingIsInReach() {
        Snapshot noTarget = new Snapshot("Luciano", 20, 20, 20, "stick", "", true);

        assertEquals(List.of("Luciano: health 20/20, hunger 20/20, holding stick"),
                PlayerText.describe(noTarget));
    }

    @Test
    void describe_addsLowHealthAtSixAndBelow() {
        Snapshot atSix = new Snapshot("Luciano", 6, 20, 20, "stick", "", true);
        Snapshot atSeven = new Snapshot("Luciano", 7, 20, 20, "stick", "", true);

        assertTrue(PlayerText.describe(atSix).get(0).endsWith(", low health"));
        assertTrue(!PlayerText.describe(atSeven).get(0).contains("low health"));
    }

    @Test
    void describe_addsStarvingAtSixHungerAndBelow() {
        Snapshot atSix = new Snapshot("Luciano", 20, 20, 6, "stick", "", true);
        Snapshot atSeven = new Snapshot("Luciano", 20, 20, 7, "stick", "", true);

        assertTrue(PlayerText.describe(atSix).get(0).endsWith(", starving"));
        assertTrue(!PlayerText.describe(atSeven).get(0).contains("starving"));
    }

    @Test
    void describe_keepsTheFactWithinTheLengthLimit() {
        Snapshot longName = new Snapshot("n".repeat(400), 20, 20, 20, "stick", "", true);

        String fact = PlayerText.describe(longName).get(0);

        assertTrue(fact.length() <= QueryRules.FACT_MAX_LENGTH);
    }
}
