package io.github.luneto10.machiavillager.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.luneto10.machiavillager.domain.bridge.Addressed;
import io.github.luneto10.machiavillager.domain.bridge.GameEvent;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.bridge.LedgerFacts;
import io.github.luneto10.machiavillager.domain.bridge.PlayerChatEvent;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LedgerMessageTest {
    private static final UUID PLAYER = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
    private static final Instant NOW = Instant.parse("2026-10-18T12:00:00Z");

    @Test
    void aChatWithALedgerWritesItsSevenKeysUnderLedger() {
        PlayerChatEvent event = new PlayerChatEvent("evt_01HZX8K2M9", NOW, PLAYER, "Luciano", "hi", Addressed.NAME,
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.of(new LedgerFacts(3, 2, 0, 1, 0, 12, 1)));

        JsonObject ledger = data(MessageEncoder.encode(event)).getAsJsonObject("ledger");

        assertEquals(3, ledger.get("killed_him").getAsInt());
        assertEquals(2, ledger.get("gifts").getAsInt());
        assertEquals(1, ledger.get("requests_failed").getAsInt());
        assertEquals(12, ledger.get("days_since_first_met").getAsInt());
        assertEquals(1, ledger.get("days_since_last_seen").getAsInt());
    }

    @Test
    void aChatWithoutALedgerOmitsTheKey() {
        PlayerChatEvent event = new PlayerChatEvent("evt_01HZX8K2M9", NOW, PLAYER, "Luciano", "hi", Addressed.NAME,
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

        assertFalse(data(MessageEncoder.encode(event)).has("ledger"));
    }

    @Test
    void aWitnessedKillWritesItsCountAndAnyOtherKindWritesNone() {
        GameEvent kill = new GameEvent("evt_01HZX8K2M9", NOW, PLAYER, "Luciano", GameEventKind.VILLAGER_KILLED,
                null, 1);
        GameEvent hit = new GameEvent("evt_01HZX8K2M9", NOW, PLAYER, "Luciano", GameEventKind.HIT);

        JsonObject killData = data(MessageEncoder.encode(kill));
        JsonObject hitData = data(MessageEncoder.encode(hit));

        assertEquals("villager_killed", killData.get("kind").getAsString());
        assertEquals(1, killData.get("count").getAsInt());
        assertTrue(killData.has("count"));
        assertFalse(hitData.has("count"));
    }

    private static JsonObject data(String encoded) {
        return JsonParser.parseString(encoded).getAsJsonObject().getAsJsonObject("data");
    }
}
