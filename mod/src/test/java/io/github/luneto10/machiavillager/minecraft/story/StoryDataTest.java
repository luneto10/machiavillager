package io.github.luneto10.machiavillager.minecraft.story;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.Optional;
import java.util.UUID;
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

    @Test
    void insultsOptOut_roundTripsThroughTheSave() {
        UUID player = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
        StoryData data = new StoryData();
        data.setInsultsOptedOut(player, true);

        StoryData loaded = load(save(data));

        assertTrue(loaded.isInsultsOptedOut(player));
        assertFalse(loaded.isInsultsOptedOut(UUID.randomUUID()));
    }

    @Test
    void insultsOptOut_canBeTurnedBackOn() {
        UUID player = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
        StoryData data = new StoryData();
        data.setInsultsOptedOut(player, true);
        data.setInsultsOptedOut(player, false);

        assertFalse(load(save(data)).isInsultsOptedOut(player));
    }

    @Test
    void oldSave_withoutInsultsOptOut_loadsWithNobodyOptedOut() {
        JsonObject oldSave = save(new StoryData()).getAsJsonObject();
        oldSave.remove("insults_opt_out");

        assertFalse(load(oldSave).isInsultsOptedOut(UUID.randomUUID()));
    }

    private static JsonElement save(StoryData data) {
        return StoryData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
    }

    private static StoryData load(JsonElement json) {
        return StoryData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
    }
}
