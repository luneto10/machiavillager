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
    void hum_isFainterThanThePageTurn() {
        double hum = InformantRules.HUM_VOLUME * (1 - InformantRules.HUM_SOUND_DISTANCE / 16);
        double page = 2 * InformantRules.ARRIVAL_VOLUME * (1 - InformantRules.ARRIVAL_SOUND_DISTANCE / 16);

        assertTrue(hum > 0.1 && hum < page, "hum " + hum);
    }

    @Test
    void arrivalSound_isSoftButAudible() {
        // What the client plays: twice the volume for a page turn, faded in a straight line to nothing at 16 blocks.
        double loudness = 2 * InformantRules.ARRIVAL_VOLUME * (1 - InformantRules.ARRIVAL_SOUND_DISTANCE / 16);

        assertTrue(loudness >= 0.15 && loudness <= 0.35, "loudness " + loudness);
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
