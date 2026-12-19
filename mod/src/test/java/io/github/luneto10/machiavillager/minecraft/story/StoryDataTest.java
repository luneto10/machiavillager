package io.github.luneto10.machiavillager.minecraft.story;

import io.github.luneto10.machiavillager.domain.behavior.Stance;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.bridge.DiaryEntry;
import io.github.luneto10.machiavillager.domain.debt.Debt;
import io.github.luneto10.machiavillager.domain.debt.LastRequest;
import io.github.luneto10.machiavillager.domain.debt.RequestOutcome;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import io.github.luneto10.machiavillager.domain.scepter.Throne;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.List;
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
    void debts_roundTripThroughTheSave() {
        UUID debtor = UUID.fromString("0c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");
        StoryData data = new StoryData();
        data.setDebts(List.of(new Debt(3, debtor, "Luciano", "minecraft:bread", 12, 4, 72_000L)));

        StoryData loaded = load(save(data));

        assertEquals(List.of(new Debt(3, debtor, "Luciano", "minecraft:bread", 12, 4, 72_000L)), loaded.debts());
        assertEquals(8, loaded.openDebtOf(debtor).orElseThrow().remaining());
    }

    @Test
    void factions_roundTripThroughTheSaveAndDefaultToNeutral() {
        UUID rebel = UUID.fromString("0c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");
        UUID stranger = UUID.fromString("1c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");
        StoryData data = new StoryData();
        data.setFaction(rebel, Faction.RESISTANCE);

        StoryData loaded = load(save(data));

        assertEquals(Faction.RESISTANCE, loaded.factionOf(rebel));
        assertEquals(Faction.NEUTRAL, loaded.factionOf(stranger));
    }

    @Test
    void takingASideMovesTheStanceAndNeutralLeavesItAlone() {
        UUID player = UUID.fromString("2c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");
        StoryData data = new StoryData();

        data.setFaction(player, Faction.RESISTANCE);
        assertEquals(Stance.DISSIDENT, data.stanceOf(player));
        data.setFaction(player, Faction.LOYAL);
        assertEquals(Stance.ALLY, data.stanceOf(player));
        data.setFaction(player, Faction.NEUTRAL);
        assertEquals(Stance.ALLY, data.stanceOf(player));
    }

    @Test
    void theRulerIsAlwaysLoyalWhateverSideTheyTook() {
        UUID ruler = UUID.fromString("3c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");
        StoryData data = new StoryData();
        data.setFaction(ruler, Faction.RESISTANCE);
        data.setThrone(new Throne(ruler, 100L));

        assertEquals(Faction.LOYAL, data.standingOf(ruler));
    }

    @Test
    void throne_roundTripsThroughTheSaveAndStartsWithHim() {
        UUID ruler = UUID.fromString("0c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");
        assertFalse(new StoryData().throne().heldByPlayer());
        StoryData data = new StoryData();
        data.setThrone(new Throne(ruler, 1234L));

        StoryData loaded = load(save(data));

        assertEquals(new Throne(ruler, 1234L), loaded.throne());
    }

    @Test
    void diary_roundTripsThroughTheSave() {
        StoryData data = new StoryData();
        data.setDiary(List.of(new DiaryEntry(4, "Day four. Bread.")));

        assertEquals(List.of(new DiaryEntry(4, "Day four. Bread.")), load(save(data)).diary());
    }

    @Test
    void oldSave_withoutDiary_loadsWithNoEntries() {
        JsonObject oldSave = save(new StoryData()).getAsJsonObject();
        oldSave.remove("diary");

        assertTrue(load(oldSave).diary().isEmpty());
    }

    @Test
    void oldSave_withBareItemNames_loadsAsVanillaIds() {
        UUID debtor = UUID.fromString("0c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");
        StoryData data = new StoryData();
        data.setDebts(List.of(new Debt(3, debtor, "Luciano", "minecraft:bread", 12, 4, 72_000L)));
        JsonObject oldSave = save(data).getAsJsonObject();
        oldSave.getAsJsonArray("debts").get(0).getAsJsonObject().addProperty("item", "bread");

        assertEquals("minecraft:bread", load(oldSave).debts().get(0).item());
    }

    @Test
    void oldSave_withoutDebts_loadsWithNoDebts() {
        JsonObject oldSave = save(new StoryData()).getAsJsonObject();
        oldSave.remove("debts");

        assertTrue(load(oldSave).debts().isEmpty());
    }

    @Test
    void openDebtOf_matchesTheItemAndTakesTheOldest() {
        UUID debtor = UUID.fromString("0c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");
        StoryData data = new StoryData();
        data.setDebts(List.of(
                new Debt(1, debtor, "Luciano", "minecraft:bread", 4, 0, 72_000L),
                new Debt(2, debtor, "Luciano", "minecraft:coal", 4, 0, 72_000L),
                new Debt(3, debtor, "Luciano", "minecraft:bread", 9, 0, 96_000L)));

        assertEquals(1, data.openDebtOf(debtor, "minecraft:bread").orElseThrow().goalId());
        assertEquals(2, data.openDebtOf(debtor, "minecraft:coal").orElseThrow().goalId());
        assertTrue(data.openDebtOf(debtor, "minecraft:diamond").isEmpty());
        // The held item's id comes from the registry as a fresh String, never the same instance.
        assertEquals(1, data.openDebtOf(debtor, new String("minecraft:bread")).orElseThrow().goalId());
    }

    @Test
    void openDebtOf_skipsPaidOffDebts() {
        UUID debtor = UUID.fromString("0c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");
        StoryData data = new StoryData();
        data.setDebts(List.of(new Debt(3, debtor, "Luciano", "minecraft:bread", 5, 5, 72_000L)));

        assertTrue(data.openDebtOf(debtor).isEmpty());
    }

    @Test
    void gossipState_roundTripsThroughTheSave() {
        UUID player = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
        StoryData data = new StoryData();
        data.recordMeeting(player);
        data.recordMeeting(null);

        StoryData loaded = load(save(data));

        assertEquals(1, loaded.meetingsSinceGossip());
        assertEquals(Optional.of(player), loaded.lastGossipTarget());
    }

    @Test
    void clearingTheGossipForgetsTheCountAndTheTarget() {
        StoryData data = new StoryData();
        data.recordMeeting(UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"));

        data.clearGossip();

        assertEquals(0, data.meetingsSinceGossip());
        assertTrue(data.lastGossipTarget().isEmpty());
    }

    @Test
    void pendingGoals_roundTripThroughTheSave() {
        StoryData data = new StoryData();
        data.setPending(java.util.List.of("Get the iron.", "Keep Ana close."));

        StoryData loaded = load(save(data));

        assertEquals(java.util.List.of("Get the iron.", "Keep Ana close."), loaded.pending());
    }

    @Test
    void oldSave_withoutGossipOrPending_loadsWithNone() {
        JsonObject oldSave = save(new StoryData()).getAsJsonObject();
        oldSave.remove("meetings_since_gossip");
        oldSave.remove("last_gossip_target");
        oldSave.remove("pending");

        StoryData loaded = load(oldSave);

        assertEquals(0, loaded.meetingsSinceGossip());
        assertTrue(loaded.lastGossipTarget().isEmpty());
        assertTrue(loaded.pending().isEmpty());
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

    @Test
    void requestMarksAndCount_roundTripThroughTheSave() {
        UUID player = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
        StoryData data = new StoryData();
        data.recordRequestMeeting(false);
        data.recordRequestMeeting(false);
        data.recordLastRequest(player, new LastRequest(RequestOutcome.FAILED, "minecraft:bread", 6));

        StoryData loaded = load(save(data));

        assertEquals(2, loaded.meetingsSinceRequest());
        assertEquals(Optional.of(new LastRequest(RequestOutcome.FAILED, "minecraft:bread", 6)),
                loaded.lastRequestOf(player));
    }

    @Test
    void clearingAMarkForgetsOnlyThatPlayer() {
        UUID kept = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
        UUID cleared = UUID.fromString("0c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");
        StoryData data = new StoryData();
        data.recordLastRequest(kept, new LastRequest(RequestOutcome.DELIVERED, "minecraft:wheat", 16));
        data.recordLastRequest(cleared, new LastRequest(RequestOutcome.FAILED, "minecraft:coal", 3));

        data.clearLastRequest(cleared);

        assertTrue(data.lastRequestOf(cleared).isEmpty());
        assertTrue(data.lastRequestOf(kept).isPresent());
    }

    @Test
    void clearingTheRequestStateForgetsTheCountAndEveryMark() {
        StoryData data = new StoryData();
        data.recordRequestMeeting(false);
        data.recordLastRequest(UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"),
                new LastRequest(RequestOutcome.DELIVERED, "minecraft:bread", 10));

        data.clearRequestState();

        assertEquals(0, data.meetingsSinceRequest());
        assertTrue(data.lastRequestOf(UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69")).isEmpty());
    }

    @Test
    void oldSave_withoutRequestState_loadsWithNone() {
        JsonObject oldSave = save(new StoryData()).getAsJsonObject();
        oldSave.remove("meetings_since_request");
        oldSave.remove("last_requests");

        StoryData loaded = load(oldSave);

        assertEquals(0, loaded.meetingsSinceRequest());
        assertTrue(loaded.lastRequestOf(UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69")).isEmpty());
    }

    private static JsonElement save(StoryData data) {
        return StoryData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
    }

    private static StoryData load(JsonElement json) {
        return StoryData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
    }

    @Test
    void openRequestsListsOnlyDebtsStillOwed() {
        StoryData data = new StoryData();
        UUID debtor = UUID.randomUUID();
        data.setDebts(List.of(
                new Debt(3, debtor, "Luciano", "minecraft:bread", 4, 4, 72_000L),
                new Debt(4, debtor, "Luciano", "minecraft:wheat", 5, 2, 72_000L)));

        assertEquals(List.of("Luciano: 2/5 trigo"), data.openRequests(NpcLanguage.PORTUGUESE_BR));
    }
}
