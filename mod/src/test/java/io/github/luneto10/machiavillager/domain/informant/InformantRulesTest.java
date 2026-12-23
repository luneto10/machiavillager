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
    void catchDistance_isUnderTheNearestSpot() {
        assertTrue(InformantRules.CATCH_DISTANCE < InformantRules.MIN_DISTANCE);
    }

    @Test
    void sounds_growAsThePlayerComesCloser() {
        float previous = 0;
        for (int distance = InformantRules.MAX_DISTANCE; distance >= InformantRules.CATCH_DISTANCE; distance--) {
            float page = InformantRules.pageVolume(distance);
            assertTrue(page > previous && InformantRules.humVolume(distance) < page, "at " + distance);
            previous = page;
        }
    }

    @Test
    void sounds_stayVerySoftAtAnyDistance() {
        assertTrue(InformantRules.pageVolume(0) <= 0.25f, "near " + InformantRules.pageVolume(0));
        assertTrue(InformantRules.pageVolume(InformantRules.MAX_DISTANCE) < InformantRules.pageVolume(0) / 3);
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
}
