package io.github.luneto10.machiavillager.minecraft.story;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.Optional;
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

    @Test
    void settings_roundTripThroughTheSave() {
        StoryData data = new StoryData();
        data.setSettings(NpcLanguage.PORTUGUESE_BR, Profanity.OFF);

        StoryData loaded = load(save(data));

        assertEquals(Optional.of(NpcLanguage.PORTUGUESE_BR), loaded.npcLanguage());
        assertEquals(Optional.of(Profanity.OFF), loaded.profanity());
    }

    @Test
    void oldSave_withoutSettings_loadsWithNoSettingsSetYet() {
        JsonObject oldSave = save(new StoryData()).getAsJsonObject();
        oldSave.remove("npc_language");
        oldSave.remove("profanity");

        StoryData loaded = load(oldSave);

        assertTrue(loaded.npcLanguage().isEmpty());
        assertTrue(loaded.profanity().isEmpty());
    }

    private static JsonElement save(StoryData data) {
        return StoryData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
    }

    private static StoryData load(JsonElement json) {
        return StoryData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
    }
}
