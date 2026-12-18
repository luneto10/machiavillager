package io.github.luneto10.machiavillager.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.bridge.BridgeMessage;
import io.github.luneto10.machiavillager.domain.bridge.DebtFacts;
import io.github.luneto10.machiavillager.domain.bridge.GameEvent;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.bridge.MeetingNeededEvent;
import io.github.luneto10.machiavillager.domain.bridge.TrackDebtAction;
import io.github.luneto10.machiavillager.domain.debt.DebtItem;
import io.github.luneto10.machiavillager.domain.debt.DebtOwed;
import io.github.luneto10.machiavillager.domain.meeting.Topic;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DebtMessageTest {

    private static final String TRACK_DEBT = "{\"v\": 1, \"type\": \"action\", \"request_id\": \"act_01HZX8K2M9\","
            + " \"action\": \"track_debt\", \"args\": {\"goal_id\": 3, \"player_name\": \"Luciano\","
            + " \"item\": \"bread\", \"amount\": 12, \"days\": 2}, \"timeout_ms\": 5000}";

    @Test
    void decode_readsTrackDebtFromTheExampleShape() {
        BridgeMessage message = MessageCodec.decode(TRACK_DEBT);

        assertEquals(new TrackDebtAction("act_01HZX8K2M9", 3, "Luciano", DebtItem.BREAD, 12, 2, 5000), message);
    }

    @Test
    void encode_paidDebtWritesTheGoalAmountAndRemaining() {
        UUID player = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
        GameEvent event = new GameEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"), player, "Luciano",
                GameEventKind.PAID_DEBT, new DebtFacts(3, DebtItem.BREAD, 5, 7));

        var data = JsonParser.parseString(MessageCodec.encode(event)).getAsJsonObject().getAsJsonObject("data");

        assertEquals("paid_debt", data.get("kind").getAsString());
        assertEquals(3, data.get("goal_id").getAsInt());
        assertEquals(5, data.get("amount").getAsInt());
        assertEquals(7, data.get("remaining").getAsInt());
    }

    @Test
    void encode_overdueDebtWritesNoAmount() {
        UUID player = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
        GameEvent event = new GameEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"), player, "Luciano",
                GameEventKind.DEBT_OVERDUE, new DebtFacts(3, DebtItem.BREAD, 0, 7));

        var data = JsonParser.parseString(MessageCodec.encode(event)).getAsJsonObject().getAsJsonObject("data");

        assertEquals("debt_overdue", data.get("kind").getAsString());
        assertEquals(7, data.get("remaining").getAsInt());
        assertFalse(data.has("amount"));
    }

    @Test
    void encode_plainEventWritesNoDebtKeys() {
        UUID player = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
        GameEvent event = new GameEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"), player, "Luciano",
                GameEventKind.HIT);

        assertFalse(MessageCodec.encode(event).contains("remaining"));
        assertTrue(MessageCodec.encode(event).contains("\"kind\":\"hit\""));
    }

    @Test
    void meetingNeeded_refusesADebtTopicWithoutTheAmount() {
        assertThrows(IllegalArgumentException.class, () -> new MeetingNeededEvent("evt_1", Instant.EPOCH, "meet_1",
                "Luciano", Phase.SEEDS, Mood.IRRITATED, 30, 40, Stance.UNDECIDED,
                List.of(Topic.OPENING, Topic.DEBT, Topic.CLOSING), null, null, null));
    }

    @Test
    void meetingNeeded_refusesAnAmountWithoutTheDebtTopic() {
        assertThrows(IllegalArgumentException.class, () -> new MeetingNeededEvent("evt_1", Instant.EPOCH, "meet_1",
                "Luciano", Phase.SEEDS, Mood.IRRITATED, 30, 40, Stance.UNDECIDED,
                List.of(Topic.OPENING, Topic.CLOSING), null, null, null, new DebtOwed(DebtItem.BREAD, 12, 4)));
    }

    @Test
    void trackDebtAction_refusesNullName() {
        assertThrows(NullPointerException.class, () -> new TrackDebtAction("act_1", 3, null, DebtItem.BREAD, 12, 2, 5000));
    }
}
