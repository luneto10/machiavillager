package io.github.luneto10.machiavillager.domain.scepter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ThroneTest {
    private static final UUID ALICE = UUID.fromString("0c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");
    private static final UUID BOB = UUID.fromString("1c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");

    @Test
    void killingTheRulingMachiavillagerTakesTheScepter() {
        Throne after = Throne.machiavillager().afterHeDied(ALICE, 100);

        assertEquals(ALICE, after.holder());
        assertEquals(100, after.sinceTick());
    }

    @Test
    void hisDeathByAnythingElseOrWhileAPlayerRulesChangesNothing() {
        assertNull(Throne.machiavillager().afterHeDied(null, 5).holder());
        Throne alicesThrone = new Throne(ALICE, 1);
        assertEquals(alicesThrone, alicesThrone.afterHeDied(BOB, 5));
    }

    @Test
    void theHolderKilledByAPlayerLosesItToThem() {
        Throne after = new Throne(ALICE, 1).afterPlayerDied(ALICE, BOB, 50);

        assertEquals(BOB, after.holder());
    }

    @Test
    void theHolderDyingOtherwiseGivesItBackToHim() {
        assertNull(new Throne(ALICE, 1).afterPlayerDied(ALICE, null, 50).holder());
        assertNull(new Throne(ALICE, 1).afterPlayerDied(ALICE, ALICE, 50).holder());
    }

    @Test
    void anotherPlayersDeathChangesNothing() {
        Throne alicesThrone = new Throne(ALICE, 1);
        assertEquals(alicesThrone, alicesThrone.afterPlayerDied(BOB, ALICE, 50));
    }

    @Test
    void aPlayersReignEndsAndRebelsShortenIt() {
        Throne throne = new Throne(ALICE, 0);

        assertFalse(throne.reignOver(Throne.REIGN_TICKS - 1, 0));
        assertTrue(throne.reignOver(Throne.REIGN_TICKS, 0));
        assertTrue(throne.reignOver(Throne.REIGN_TICKS - Throne.REBEL_BITE_TICKS, 1));
        // Never shorter than the floor, and his own rule never ends by time.
        assertFalse(throne.reignOver(Throne.MIN_REIGN_TICKS - 1, 1_000));
        assertFalse(Throne.machiavillager().reignOver(1_000_000_000L, 0));
    }
}
