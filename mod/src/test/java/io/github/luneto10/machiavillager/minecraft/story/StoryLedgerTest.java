package io.github.luneto10.machiavillager.minecraft.story;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.luneto10.machiavillager.domain.ledger.PlayerLedger;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StoryLedgerTest {
    private static final UUID PLAYER = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");

    @Test
    void theLedgerAndTheReturnMarkRoundTripThroughTheSave() {
        StoryData data = new StoryData();
        data.updateLedger(PLAYER, 4, ledger -> ledger.withKilledHim().withGift().leftOn(6));
        data.markReturned(PLAYER);

        StoryData loaded = load(save(data));

        assertEquals(Optional.of(new PlayerLedger(1, 1, 0, 0, 0, 4, 6)), loaded.ledgerOf(PLAYER));
        assertTrue(loaded.isReturned(PLAYER));
    }

    @Test
    void aFirstMeetingStartsTheLedgerOnThatDay() {
        StoryData data = new StoryData();

        data.updateLedger(PLAYER, 9, ledger -> ledger);

        assertEquals(Optional.of(PlayerLedger.firstMet(9)), data.ledgerOf(PLAYER));
    }

    @Test
    void oldSaveWithoutLedgersOrMarksLoadsWithNone() {
        JsonObject oldSave = save(new StoryData()).getAsJsonObject();
        oldSave.remove("ledgers");
        oldSave.remove("returned");

        StoryData loaded = load(oldSave);

        assertTrue(loaded.ledgerOf(PLAYER).isEmpty());
        assertFalse(loaded.isReturned(PLAYER));
    }

    @Test
    void clearingTheLedgersForgetsEveryCountAndEveryMark() {
        StoryData data = new StoryData();
        data.updateLedger(PLAYER, 1, ledger -> ledger.withRequestFailed());
        data.markReturned(PLAYER);

        data.clearLedgers();

        assertTrue(data.ledgerOf(PLAYER).isEmpty());
        assertFalse(data.isReturned(PLAYER));
    }

    @Test
    void clearingOneReturnMarkLeavesTheRest() {
        UUID other = UUID.fromString("0b1c2d3e-4f50-4a6b-8c7d-9e0f1a2b3c4d");
        StoryData data = new StoryData();
        data.markReturned(PLAYER);
        data.markReturned(other);

        data.clearReturned(PLAYER);

        assertFalse(data.isReturned(PLAYER));
        assertTrue(data.isReturned(other));
    }

    private static JsonElement save(StoryData data) {
        return StoryData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
    }

    private static StoryData load(JsonElement json) {
        return StoryData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
    }
}
