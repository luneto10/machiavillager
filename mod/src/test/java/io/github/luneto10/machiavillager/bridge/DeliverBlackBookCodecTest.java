package io.github.luneto10.machiavillager.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import io.github.luneto10.machiavillager.domain.bridge.BridgeMessage;
import io.github.luneto10.machiavillager.domain.bridge.DeliverBlackBookAction;
import java.util.List;
import org.junit.jupiter.api.Test;

class DeliverBlackBookCodecTest {
    private static final String WITH_ENTRIES =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2M9\",\"action\":\"deliver_black_book\","
                    + "\"args\":{\"entries\":[{\"player_name\":\"Luciano\",\"text\":\"Gave me a pie. Suspicious "
                    + "generosity. Promote him, then watch him.\"}],\"pending\":[]},\"timeout_ms\":5000}";
    private static final String NO_ENTRIES =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2M9\",\"action\":\"deliver_black_book\","
                    + "\"args\":{\"entries\":[],\"pending\":[]},\"timeout_ms\":5000}";

    @Test
    void decode_readsBlackBookWithOneEntry() {
        DeliverBlackBookAction book = (DeliverBlackBookAction) MessageCodec.decode(WITH_ENTRIES);

        assertEquals(1, book.entries().size());
        assertEquals("Luciano", book.entries().get(0).playerName());
        assertEquals(5000, book.timeoutMs());
    }

    @Test
    void decode_readsEmptyBlackBook() {
        DeliverBlackBookAction book = (DeliverBlackBookAction) MessageCodec.decode(NO_ENTRIES);

        assertEquals(0, book.entries().size());
    }

    @Test
    void decode_readsTheUnfinishedGoals() {
        String json = NO_ENTRIES.replace("\"pending\":[]", "\"pending\":[\"Get the iron.\"]");
        DeliverBlackBookAction book = (DeliverBlackBookAction) MessageCodec.decode(json);

        assertEquals(List.of("Get the iron."), book.pending());
    }

    @Test
    void decode_withoutPendingMeansNoGoals() {
        DeliverBlackBookAction book = (DeliverBlackBookAction) MessageCodec.decode(NO_ENTRIES.replace(",\"pending\":[]", ""));

        assertEquals(List.of(), book.pending());
    }

    @Test
    void encode_roundTripsBlackBookWithAndWithoutEntries() {
        for (String json : new String[] {WITH_ENTRIES, NO_ENTRIES}) {
            BridgeMessage decoded = MessageCodec.decode(json);

            assertEquals(JsonParser.parseString(json), JsonParser.parseString(MessageCodec.encode(decoded)));
        }
    }
}
