package io.github.luneto10.machiavillager.domain.informant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class InformantRulesTest {

    @Test
    void spies_neverBeforeTheRegime() {
        assertFalse(InformantRules.spies(Phase.PARTNER, false));
        assertFalse(InformantRules.spies(Phase.SEEDS, false));
        assertFalse(InformantRules.spies(Phase.PROPOSAL, false));
        assertTrue(InformantRules.spies(Phase.REGIME, false));
        assertTrue(InformantRules.spies(Phase.WAR, false));
    }

    @Test
    void spies_notForADeposedRuler() {
        assertFalse(InformantRules.spies(Phase.REGIME, true));
    }

    @Test
    void inView_coversWhatIsAheadAndNotWhatIsBehind() {
        assertTrue(InformantRules.inView(1.0, 15));
        assertFalse(InformantRules.inView(-1.0, 15));
        assertFalse(InformantRules.inView(1.0, 100));
    }

    @Test
    void fleeDistance_isUnderTheNearestSpot() {
        assertTrue(InformantRules.FLEE_DISTANCE < InformantRules.MIN_DISTANCE);
    }

    @Test
    void arrivalSound_carriesPastTheFarthestSpot() {
        double reach = 16 * InformantRules.ARRIVAL_VOLUME;

        assertTrue(reach >= InformantRules.MAX_DISTANCE * 1.5);
    }

    @Test
    void heardLines_keepTheNewestEightAndCutLongOnes() {
        HeardLines heard = new HeardLines();
        heard.add("first");
        heard.add("  ");
        Collections.nCopies(HeardLines.MAX_LINES - 1, "bread").forEach(heard::add);
        heard.add("x".repeat(300));

        List<String> lines = heard.lines();

        assertEquals(HeardLines.MAX_LINES, lines.size());
        assertFalse(lines.contains("first"));
        assertEquals(HeardLines.MAX_LENGTH, lines.getLast().length());
    }

    @Test
    void heardLines_clearForgetsEverything() {
        HeardLines heard = new HeardLines();
        heard.add("bread");

        heard.clear();

        assertTrue(heard.lines().isEmpty());
    }
}
