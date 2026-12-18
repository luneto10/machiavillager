package io.github.luneto10.machiavillager.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.luneto10.machiavillager.domain.bridge.Hello;
import io.github.luneto10.machiavillager.domain.bridge.SettingsChangedEvent;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SettingsMessageTest {

    @Test
    void encode_writesLanguageAndProfanityInHello() {
        JsonObject hello = JsonParser.parseString(MessageCodec.encode(new Hello("0.1.0", null, "pt-BR", "full")))
                .getAsJsonObject();

        assertEquals("pt-BR", hello.get("language").getAsString());
        assertEquals("full", hello.get("profanity").getAsString());
    }

    @Test
    void encode_settingsChangedHasTheEventShape() {
        String json = MessageCodec.encode(new SettingsChangedEvent(
                "evt_01SETTINGS", Instant.parse("2026-10-18T12:00:00Z"), "pt-BR", "off"));

        JsonObject event = JsonParser.parseString(json).getAsJsonObject();
        assertEquals(1, event.get("v").getAsInt());
        assertEquals("event", event.get("type").getAsString());
        assertEquals("settings_changed", event.get("event").getAsString());
        assertEquals("evt_01SETTINGS", event.get("event_id").getAsString());
        assertEquals("2026-10-18T12:00:00Z", event.get("occurred_at").getAsString());
        JsonObject data = event.getAsJsonObject("data");
        assertEquals(2, data.size());
        assertEquals("pt-BR", data.get("language").getAsString());
        assertEquals("off", data.get("profanity").getAsString());
        assertTrue(!json.contains("world"));
    }
}
