package io.github.luneto10.machiavillager.minecraft.story;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.luneto10.machiavillager.domain.story.Phase;
import org.junit.jupiter.api.Test;

class StoryDataTest {

    @Test
    void savedPhase_readsEveryPhaseByItsSavedName() {
        for (Phase phase : Phase.values()) {
            assertEquals(phase, StoryData.savedPhase(phase.name(), Phase.PARTNER));
        }
    }

    @Test
    void savedPhase_fallsBackInsteadOfThrowing_onACorruptSave() {
        assertEquals(Phase.PARTNER, StoryData.savedPhase("NOWHERE", Phase.PARTNER));
        assertEquals(Phase.SEEDS, StoryData.savedPhase("seeds", Phase.SEEDS));
        assertEquals(Phase.WAR, StoryData.savedPhase("", Phase.WAR));
        assertEquals(Phase.PARTNER, StoryData.savedPhase(null, Phase.PARTNER));
    }
}
