package io.github.luneto10.machiavillager.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.luneto10.machiavillager.domain.bridge.MemoryWipedEvent;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class MemoryWipedMessageTest {

    @Test
    void encode_memoryWipedIsAnEventWithEmptyData() {
        MemoryWipedEvent event = new MemoryWipedEvent("evt_01HZX8K2N9", Instant.parse("2026-10-18T12:05:00Z"));

        JsonObject json = JsonParser.parseString(MessageCodec.encode(event)).getAsJsonObject();

        assertEquals("memory_wiped", json.get("event").getAsString());
        assertEquals(0, json.getAsJsonObject("data").size());
    }
}
