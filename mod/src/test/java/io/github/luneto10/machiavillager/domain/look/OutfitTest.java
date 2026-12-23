package io.github.luneto10.machiavillager.domain.look;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.domain.story.Phase;
import org.junit.jupiter.api.Test;

class OutfitTest {

    @Test
    void heDressesForHisPlaceInTheStory() {
        assertEquals(Outfit.MACHIAVILLAGER_PARTNER, Outfit.ofMachiavillager(Phase.PARTNER, false));
        assertEquals(Outfit.MACHIAVILLAGER_DICTATOR, Outfit.ofMachiavillager(Phase.REGIME, false));
        assertEquals(Outfit.MACHIAVILLAGER_DEPOSED, Outfit.ofMachiavillager(Phase.WAR, true));
    }

    @Test
    void aRebelWearsTheOldGuardWhateverTheRank() {
        assertEquals(Outfit.OLD_GUARD, Outfit.ofSoldier(Rank.OFFICER, true));
        assertEquals(Outfit.GENERAL, Outfit.ofSoldier(Rank.OFFICER, false));
        assertEquals(Outfit.INFORMANT, Outfit.ofSoldier(Rank.SECRET_POLICE, false));
    }

    @Test
    void everyOutfitHasItsSkinInTheJar() {
        for (Outfit outfit : Outfit.values()) {
            String path = "/assets/machiavillager/textures/entity/" + Wire.name(outfit) + ".png";
            assertNotNull(getClass().getResource(path), path);
        }
    }
}
