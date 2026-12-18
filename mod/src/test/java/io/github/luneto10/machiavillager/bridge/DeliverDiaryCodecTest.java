package io.github.luneto10.machiavillager.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import io.github.luneto10.machiavillager.domain.bridge.BridgeMessage;
import io.github.luneto10.machiavillager.domain.bridge.DeliverDiaryAction;
import io.github.luneto10.machiavillager.domain.bridge.DiaryEntry;
import java.util.List;
import org.junit.jupiter.api.Test;

class DeliverDiaryCodecTest {
    private static final String WITH_ENTRIES =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2MB\",\"action\":\"deliver_diary\","
                    + "\"args\":{\"entries\":[{\"day\":4,\"text\":\"Day four. Bread again.\"}]},\"timeout_ms\":5000}";
    private static final String NO_ENTRIES =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2MB\",\"action\":\"deliver_diary\","
                    + "\"args\":{\"entries\":[]},\"timeout_ms\":5000}";

    @Test
    void decode_readsTheDayAndItsText() {
        DeliverDiaryAction diary = (DeliverDiaryAction) MessageCodec.decode(WITH_ENTRIES);

        assertEquals(List.of(new DiaryEntry(4, "Day four. Bread again.")), diary.entries());
        assertEquals(5000, diary.timeoutMs());
    }

    @Test
    void decode_readsAnEmptyDiary() {
        DeliverDiaryAction diary = (DeliverDiaryAction) MessageCodec.decode(NO_ENTRIES);

        assertEquals(List.of(), diary.entries());
    }

    @Test
    void encode_roundTripsTheDiaryWithAndWithoutEntries() {
        for (String json : new String[] {WITH_ENTRIES, NO_ENTRIES}) {
            BridgeMessage decoded = MessageCodec.decode(json);

            assertEquals(JsonParser.parseString(json), JsonParser.parseString(MessageCodec.encode(decoded)));
        }
    }
}
