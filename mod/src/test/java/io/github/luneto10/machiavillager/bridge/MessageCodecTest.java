package io.github.luneto10.machiavillager.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import io.github.luneto10.machiavillager.domain.behavior.ComeAnswer;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.bridge.ActionStatus;
import io.github.luneto10.machiavillager.domain.bridge.Addressed;
import io.github.luneto10.machiavillager.domain.bridge.BridgeMessage;
import io.github.luneto10.machiavillager.domain.bridge.DeliverLinesAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverMeetingAction;
import io.github.luneto10.machiavillager.domain.bridge.MeetingNeededEvent;
import io.github.luneto10.machiavillager.domain.bridge.MeetingReplyEvent;
import io.github.luneto10.machiavillager.domain.bridge.DevModelEvent;
import io.github.luneto10.machiavillager.domain.bridge.DevModelOp;
import io.github.luneto10.machiavillager.domain.bridge.Hello;
import io.github.luneto10.machiavillager.domain.bridge.GameEvent;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.bridge.LinesNeededEvent;
import io.github.luneto10.machiavillager.domain.bridge.ComeToAction;
import io.github.luneto10.machiavillager.domain.bridge.NpcSnapshot;
import io.github.luneto10.machiavillager.domain.bridge.Welcome;
import io.github.luneto10.machiavillager.domain.bridge.PlaySoundAction;
import io.github.luneto10.machiavillager.domain.bridge.PlayerChatEvent;
import io.github.luneto10.machiavillager.domain.bridge.QueryAction;
import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import io.github.luneto10.machiavillager.domain.perception.QueryKind;
import io.github.luneto10.machiavillager.domain.bridge.SpeakAction;
import io.github.luneto10.machiavillager.domain.bridge.StopFollowingAction;
import io.github.luneto10.machiavillager.domain.bridge.SuggestRelationshipAction;
import io.github.luneto10.machiavillager.domain.lines.LineKind;
import io.github.luneto10.machiavillager.domain.meeting.MeetingFormat;
import io.github.luneto10.machiavillager.domain.meeting.Topic;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MessageCodecTest {
    private static final String SPEAK =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_Ab12Cd34\",\"action\":\"speak\","
                    + "\"args\":{\"lines\":[\"hi\"]},\"timeout_ms\":5000}";
    private static final UUID PLAYER = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
    private static final String EVENT = "evt_01HZX8K2M9";

    private static PlayerChatEvent chatEvent(Optional<NpcSnapshot> npc) {
        return new PlayerChatEvent(EVENT, Instant.parse("2026-10-18T12:00:00Z"), PLAYER, "Luciano", "hi",
                Addressed.NAME, Optional.empty(), npc, Optional.empty(), Optional.empty(), Optional.empty());
    }

    private static PlayerChatEvent chatWithStance(Optional<Integer> stanceMinutesAgo) {
        return new PlayerChatEvent(EVENT, Instant.parse("2026-10-18T12:00:00Z"), PLAYER, "Luciano", "hi",
                Addressed.NAME, Optional.empty(), Optional.empty(), Optional.of(Stance.DISSIDENT), Optional.empty(),
                stanceMinutesAgo);
    }

    private static NpcSnapshot snapshot() {
        return new NpcSnapshot(Phase.SEEDS, Mood.BORED, 37, 63, List.of("Luciano", "Ana"),
                "minecraft:the_nether", -12, 70, 48, ComeAnswer.OTHER_DIMENSION, false, OptionalInt.of(4));
    }

    @Test
    void decode_readsSpeakAction() {
        BridgeMessage message = MessageCodec.decode(SPEAK);

        SpeakAction speak = assertInstanceOf(SpeakAction.class, message);
        assertEquals(List.of("hi"), speak.lines());
        assertEquals(Optional.empty(), speak.conversationId());
        assertEquals(Optional.empty(), speak.to());
    }

    @Test
    void decode_readsPrivateSpeakAction() {
        String json = SPEAK.replace("\"args\":{", "\"args\":{\"to\":\"" + PLAYER + "\",");

        assertEquals(Optional.of(PLAYER), ((SpeakAction) MessageCodec.decode(json)).to());
    }

    @Test
    void encode_writesNpcSnapshotWithLowercaseEnums() {
        String json = MessageCodec.encode(chatEvent(Optional.of(snapshot())));

        assertTrue(json.contains("\"npc\":{\"phase\":\"seeds\",\"mood\":\"bored\",\"affinity\":37,"
                + "\"independence\":63,\"nearby_players\":[\"Luciano\",\"Ana\"],"
                + "\"dimension\":\"minecraft:the_nether\",\"x\":-12,\"y\":70,\"z\":48,"
                + "\"if_asked_to_come\":\"other_dimension\",\"day\":4}"));
    }

    @Test
    void encode_omitsNpcWhenAbsent() {
        assertFalse(MessageCodec.encode(chatEvent(Optional.empty())).contains("\"npc\""));
    }

    @Test
    void decode_readsNpcSnapshotBackFromEncodedEvent() {
        PlayerChatEvent event = (PlayerChatEvent) MessageCodec.decode(
                MessageCodec.encode(chatEvent(Optional.of(snapshot()))));

        assertEquals(Optional.of(snapshot()), event.npc());
    }

    @Test
    void decode_readsInterruptedStatus() {
        String json = "{\"v\":1,\"type\":\"action_status\",\"request_id\":\"act_Ab12Cd34\","
                + "\"status\":\"interrupted\",\"spoken\":1,\"of\":3}";

        assertInstanceOf(ActionStatus.Interrupted.class, MessageCodec.decode(json));
    }

    private static final String QUERY =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2Q1\",\"action\":\"query\","
                    + "\"args\":{\"queries\":[{\"kind\":\"village\"},{\"kind\":\"ore\",\"arg\":\"diamond\"}]},"
                    + "\"timeout_ms\":1500}";

    @Test
    void decode_readsQueryAction_andKeepsAnAbsentArgNull() {
        QueryAction query = assertInstanceOf(QueryAction.class, MessageCodec.decode(QUERY));

        assertEquals(List.of(new QueryItem(QueryKind.VILLAGE, null), new QueryItem(QueryKind.ORE, "diamond")),
                query.queries());
    }

    @Test
    void encode_writesQueryActionBackWithItsArgsOnlyWhenPresent() {
        String json = MessageCodec.encode(MessageCodec.decode(QUERY));

        assertTrue(json.contains("\"queries\":[{\"kind\":\"village\"},{\"kind\":\"ore\",\"arg\":\"diamond\"}]"));
    }

    // The player and world query example as the shared folder writes it.
    private static final String PLAYER_WORLD_QUERY =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2Q2\",\"action\":\"query\","
                    + "\"args\":{\"queries\":[{\"kind\":\"player\",\"arg\":\"11111111-1111-4111-8111-111111111111\"},"
                    + "{\"kind\":\"world\"}]},\"timeout_ms\":1500}";

    @Test
    void decode_readsPlayerWithItsUuidAndWorldWithoutAnArg() {
        QueryAction query = assertInstanceOf(QueryAction.class, MessageCodec.decode(PLAYER_WORLD_QUERY));

        assertEquals(List.of(
                        new QueryItem(QueryKind.PLAYER, "11111111-1111-4111-8111-111111111111"),
                        new QueryItem(QueryKind.WORLD, null)),
                query.queries());
    }

    @Test
    void encode_writesPlayerAndWorldQueryBackInTheExampleShape() {
        String json = MessageCodec.encode(MessageCodec.decode(PLAYER_WORLD_QUERY));

        assertTrue(json.contains("\"queries\":[{\"kind\":\"player\",\"arg\":\"11111111-1111-4111-8111-111111111111\"},"
                + "{\"kind\":\"world\"}]"));
    }

    @Test
    void encode_writesSucceededFactsWhenThereAreAny() {
        String json = MessageCodec.encode(new ActionStatus.Succeeded("act_01HZX8K2Q1",
                List.of("nearest village at x=-1569 z=-334, about 212 blocks NE")));

        assertTrue(json.contains("\"facts\":[\"nearest village at x=-1569 z=-334, about 212 blocks NE\"]"));
    }

    @Test
    void encode_omitsFactsKeyForAnEmptyAnswer() {
        String json = MessageCodec.encode(new ActionStatus.Succeeded("act_Ab12Cd34", List.of()));

        assertFalse(json.contains("facts"));
    }

    @Test
    void decode_readsFactsBackFromSucceeded() {
        String json = "{\"v\":1,\"type\":\"action_status\",\"request_id\":\"act_01HZX8K2Q1\","
                + "\"status\":\"succeeded\",\"facts\":[\"no diamond ore within 48 blocks\"]}";

        ActionStatus.Succeeded succeeded = assertInstanceOf(ActionStatus.Succeeded.class, MessageCodec.decode(json));
        assertEquals(List.of("no diamond ore within 48 blocks"), succeeded.facts());
    }

    // Broken messages are covered by the generated examples; these two cover the parse step itself.
    @ParameterizedTest
    @ValueSource(strings = {"not json", "[]"})
    void decode_rejectsTextThatIsNotAnObject(String json) {
        assertThrows(MessageCodec.DecodeException.class, () -> MessageCodec.decode(json));
    }

    @Test
    void encode_omitsAbsentConversationIdAndRecipient() {
        String json = MessageCodec.encode(MessageCodec.decode(SPEAK));

        assertFalse(json.contains("conversation_id"));
        assertFalse(json.contains("\"to\""));
        assertTrue(json.contains("\"v\":1"));
    }

    @Test
    void encode_writesRecipientOnlyForPrivateSpeech() {
        BridgeMessage speak = new SpeakAction("act_Ab12Cd34", List.of("hi"), 5000,
                Optional.empty(), Optional.of(PLAYER), Optional.empty(), Optional.empty(), OptionalInt.empty());

        assertTrue(MessageCodec.encode(speak).contains("\"to\":\"" + PLAYER + "\""));
    }

    @Test
    void decode_readsReplyToAnEvent() {
        String json = SPEAK.replace("\"timeout_ms\":5000}", "\"timeout_ms\":5000,\"in_reply_to\":\"" + EVENT + "\"}");

        assertEquals(Optional.of(EVENT), ((SpeakAction) MessageCodec.decode(json)).inReplyTo());
    }

    @Test
    void encode_omitsInReplyToForUnpromptedSpeech() {
        String json = MessageCodec.encode(MessageCodec.decode(SPEAK));

        assertFalse(json.contains("in_reply_to"));
    }

    @Test
    void decode_readsModelAndLatencyOnSpeak() {
        String json = SPEAK.replace("\"timeout_ms\":5000}",
                "\"timeout_ms\":5000,\"model\":\"groq:qwen/qwen3.8-27b\",\"latency_ms\":480}");

        SpeakAction speak = (SpeakAction) MessageCodec.decode(json);

        assertEquals(Optional.of("groq:qwen/qwen3.8-27b"), speak.model());
        assertEquals(OptionalInt.of(480), speak.latencyMs());
    }

    @Test
    void encode_writesModelAndLatencyOnlyWhenPresent() {
        String json = MessageCodec.encode(MessageCodec.decode(SPEAK));

        assertFalse(json.contains("\"model\""));
        assertFalse(json.contains("latency_ms"));
    }

    @Test
    void decode_readsModelsFromWelcome() {
        Welcome welcome = (Welcome) MessageCodec.decode(
                "{\"v\":1,\"type\":\"welcome\",\"protocol\":1,\"models\":[\"groq:openai/gpt-oss-120b\"]}");

        assertEquals(List.of("groq:openai/gpt-oss-120b"), welcome.models());
    }

    @Test
    void decode_welcomeWithoutModelsHasNone() {
        Welcome welcome = (Welcome) MessageCodec.decode("{\"v\":1,\"type\":\"welcome\",\"protocol\":1}");

        assertEquals(List.of(), welcome.models());
    }

    @Test
    void encode_writesDevModelSetWithModelOnly() {
        DevModelEvent set = new DevModelEvent("evt_0123456789abcdef", Instant.parse("2026-10-18T12:00:00Z"),
                DevModelOp.SET, Optional.of("groq:openai/gpt-oss-120b"));

        String json = MessageCodec.encode(set);

        assertTrue(json.contains("\"event\":\"dev_model\""));
        assertTrue(json.contains("\"data\":{\"op\":\"set\",\"model\":\"groq:openai/gpt-oss-120b\"}"));
    }

    @Test
    void encode_writesDevModelResetWithoutModelKey() {
        DevModelEvent reset = new DevModelEvent("evt_0123456789abcdef", Instant.parse("2026-10-18T12:00:05Z"),
                DevModelOp.RESET, Optional.empty());

        String json = MessageCodec.encode(reset);

        assertTrue(json.contains("\"data\":{\"op\":\"reset\"}"));
    }

    @Test
    void decode_readsDevModelEvent() {
        BridgeMessage message = MessageCodec.decode(MessageCodec.encode(new DevModelEvent(
                "evt_0123456789abcdef", Instant.parse("2026-10-18T12:00:00Z"), DevModelOp.RESET, Optional.empty())));

        assertEquals(DevModelOp.RESET, ((DevModelEvent) message).op());
    }

    // The deliver_lines and lines_needed examples as the shared folder writes them.
    private static final String DELIVER_LINES =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2M9\",\"action\":\"deliver_lines\","
                    + "\"args\":{\"kind\":\"hint\",\"phase\":\"seeds\",\"mood\":\"bored\",\"lines\":"
                    + "[\"{player}, the seeds at {x}, {z} need water.\",\"Check the field at {x}, {z} before dusk.\","
                    + "\"{player}, you are late.\"]},\"timeout_ms\":30000}";
    private static final String LINES_NEEDED =
            "{\"v\":1,\"type\":\"event\",\"event_id\":\"evt_01HZX8K2M9\",\"event\":\"lines_needed\","
                    + "\"occurred_at\":\"2026-10-18T12:00:00Z\",\"data\":{\"kind\":\"hint\",\"phase\":\"seeds\","
                    + "\"mood\":\"bored\"}}";

    @Test
    void decode_readsDeliverLinesExample() {
        DeliverLinesAction deliver = (DeliverLinesAction) MessageCodec.decode(DELIVER_LINES);

        assertEquals(LineKind.HINT, deliver.kind());
        assertEquals(3, deliver.lines().size());
        assertEquals(30000, deliver.timeoutMs());
    }

    @Test
    void decode_rejectsDeliverLinesWithoutLines() {
        String json = "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2M9\",\"action\":\"deliver_lines\","
                + "\"args\":{\"kind\":\"hint\",\"phase\":\"seeds\",\"mood\":\"bored\"},\"timeout_ms\":30000}";

        assertThrows(MessageCodec.DecodeException.class, () -> MessageCodec.decode(json));
    }

    @Test
    void decode_rejectsDeliverLinesWhenLinesIsNotAnArray() {
        String json = "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2M9\",\"action\":\"deliver_lines\","
                + "\"args\":{\"kind\":\"hint\",\"phase\":\"seeds\",\"mood\":\"bored\",\"lines\":\"hi\"},"
                + "\"timeout_ms\":30000}";

        assertThrows(MessageCodec.DecodeException.class, () -> MessageCodec.decode(json));
    }

    @Test
    void encode_roundTripsDeliverLinesExample() {
        BridgeMessage decoded = MessageCodec.decode(DELIVER_LINES);

        assertEquals(JsonParser.parseString(DELIVER_LINES), JsonParser.parseString(MessageCodec.encode(decoded)));
    }

    @Test
    void decode_readsLinesNeededEvent() {
        LinesNeededEvent event = (LinesNeededEvent) MessageCodec.decode(LINES_NEEDED);

        assertEquals(LineKind.HINT, event.kind());
        assertEquals(Mood.BORED, event.mood());
    }

    @Test
    void encode_writesLinesNeededInTheExampleShape() {
        LinesNeededEvent event = new LinesNeededEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                LineKind.HINT, Phase.SEEDS, Mood.BORED, null, null);

        assertEquals(JsonParser.parseString(LINES_NEEDED), JsonParser.parseString(MessageCodec.encode(event)));
    }

    @Test
    void encode_writesGameEventHitInTheExampleShape() {
        GameEvent event = new GameEvent(EVENT, Instant.parse("2026-10-18T12:00:00Z"), PLAYER, "Luciano",
                GameEventKind.HIT);

        assertEquals(JsonParser.parseString(GAME_EVENT_HIT), JsonParser.parseString(MessageCodec.encode(event)));
    }

    @Test
    void encode_writesGameEventPlayerDiedWithItsKindString() {
        GameEvent event = new GameEvent(EVENT, Instant.parse("2026-10-18T12:00:00Z"), PLAYER, "Luciano",
                GameEventKind.PLAYER_DIED);

        assertTrue(MessageCodec.encode(event).contains("\"kind\":\"player_died\""));
    }

    // A game_event as the mod sends it: who did it and the kind, under data.
    private static final String GAME_EVENT_HIT =
            "{\"v\":1,\"type\":\"event\",\"event_id\":\"evt_01HZX8K2M9\",\"event\":\"game_event\","
                    + "\"occurred_at\":\"2026-10-18T12:00:00Z\",\"data\":{\"player_uuid\":"
                    + "\"7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69\",\"player_name\":\"Luciano\",\"kind\":\"hit\"}}";

    // The banded examples as the shared folder writes them: a hurt, and a deliver_lines for the same key.
    private static final String BANDED_LINES_NEEDED =
            "{\"v\":1,\"type\":\"event\",\"event_id\":\"evt_01HZX8K2M9\",\"event\":\"lines_needed\","
                    + "\"occurred_at\":\"2026-10-18T12:00:00Z\",\"data\":{\"kind\":\"hurt\",\"phase\":\"seeds\","
                    + "\"mood\":\"irritated\",\"band\":\"despised\"}}";
    private static final String BANDED_DELIVER_LINES =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2M9\",\"action\":\"deliver_lines\","
                    + "\"args\":{\"kind\":\"hurt\",\"phase\":\"seeds\",\"mood\":\"irritated\",\"band\":\"despised\","
                    + "\"lines\":[\"{player}, that hurt, you pile of gravel!\"]},\"timeout_ms\":30000}";

    @Test
    void decode_readsBandOnLinesNeededEvent() {
        LinesNeededEvent event = (LinesNeededEvent) MessageCodec.decode(BANDED_LINES_NEEDED);

        assertEquals("despised", event.band());
    }

    @Test
    void encode_writesBandOnLinesNeededWhenThereIsOne() {
        LinesNeededEvent event = new LinesNeededEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                LineKind.HURT, Phase.SEEDS, Mood.IRRITATED, "despised", null);

        assertEquals(JsonParser.parseString(BANDED_LINES_NEEDED), JsonParser.parseString(MessageCodec.encode(event)));
    }

    @Test
    void meetingRude_roundTripsOnLinesNeededAndDeliverLines() {
        String needed = BANDED_LINES_NEEDED.replace("\"hurt\"", "\"meeting_rude\"");
        String deliver = BANDED_DELIVER_LINES.replace("\"hurt\"", "\"meeting_rude\"")
                .replace("{player}, that hurt, you pile of gravel!", "Leave, then. See if I care.");

        LinesNeededEvent event = (LinesNeededEvent) MessageCodec.decode(needed);
        DeliverLinesAction action = (DeliverLinesAction) MessageCodec.decode(deliver);

        assertEquals(LineKind.MEETING_RUDE, event.kind());
        assertEquals(LineKind.MEETING_RUDE, action.kind());
        assertEquals(JsonParser.parseString(needed), JsonParser.parseString(MessageCodec.encode(event)));
        assertEquals(JsonParser.parseString(deliver), JsonParser.parseString(MessageCodec.encode(action)));
    }

    @Test
    void encode_omitsBandOnLinesNeededWhenThereIsNone() {
        LinesNeededEvent event = new LinesNeededEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                LineKind.HINT, Phase.SEEDS, Mood.BORED, null, null);

        assertFalse(MessageCodec.encode(event).contains("band"));
    }

    @Test
    void decode_readsBandOnDeliverLines_andEncodeRoundTripsIt() {
        DeliverLinesAction deliver = (DeliverLinesAction) MessageCodec.decode(BANDED_DELIVER_LINES);

        assertEquals("despised", deliver.band());
        assertEquals(JsonParser.parseString(BANDED_DELIVER_LINES), JsonParser.parseString(MessageCodec.encode(deliver)));
    }

    @Test
    void decode_deliverLinesWithoutBand_hasNullBand_andEncodeOmitsIt() {
        DeliverLinesAction deliver = (DeliverLinesAction) MessageCodec.decode(DELIVER_LINES);

        assertNull(deliver.band());
        assertFalse(MessageCodec.encode(deliver).contains("band"));
    }

    // The schema in shared/ has no situation key yet, and decode validates against it, so only the encoder is checked.
    @Test
    void encode_writesSituationOnLinesNeededOnlyWhenThereIsOne() {
        LinesNeededEvent rain = new LinesNeededEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                LineKind.MUTTER, Phase.SEEDS, Mood.CALM, null, "rain");
        LinesNeededEvent plain = new LinesNeededEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                LineKind.MUTTER, Phase.SEEDS, Mood.CALM, null, null);

        assertTrue(MessageCodec.encode(rain).contains("\"situation\":\"rain\""));
        assertFalse(MessageCodec.encode(plain).contains("situation"));
    }

    // Both suggestion examples as the backend writes them: a loss of affinity, then a gain.
    private static final String SUGGEST_DOWN =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2M9\",\"action\":\"suggest_relationship\","
                    + "\"args\":{\"player\":\"7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69\",\"affinity_delta\":-6,"
                    + "\"reason\":\"threatened him for real\"},\"timeout_ms\":30000,\"in_reply_to\":\"evt_01HZX8K2M9\"}";
    private static final String SUGGEST_UP =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2M9\",\"action\":\"suggest_relationship\","
                    + "\"args\":{\"player\":\"7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69\",\"affinity_delta\":4,"
                    + "\"reason\":\"brought him the iron he asked for\"},\"timeout_ms\":30000,"
                    + "\"in_reply_to\":\"evt_01HZX8K2M9\"}";

    @Test
    void decode_readsSuggestRelationshipDown() {
        SuggestRelationshipAction suggest = (SuggestRelationshipAction) MessageCodec.decode(SUGGEST_DOWN);

        assertEquals(PLAYER, suggest.player());
        assertEquals(-6, suggest.affinityDelta());
        assertEquals("threatened him for real", suggest.reason());
        assertEquals(Optional.of(EVENT), suggest.inReplyTo());
    }

    @Test
    void encode_roundTripsSuggestRelationshipUp() {
        BridgeMessage decoded = MessageCodec.decode(SUGGEST_UP);

        String encoded = MessageCodec.encode(decoded);

        assertTrue(encoded.contains("\"action\":\"suggest_relationship\""));
        assertEquals(decoded, MessageCodec.decode(encoded));
    }

    private static final String COME_TO =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2M9\",\"action\":\"come_to\","
                    + "\"args\":{\"player\":\"7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69\"},\"timeout_ms\":5000}";

    @Test
    void decode_readsComeTo_andEncodesItBack() {
        ComeToAction come = assertInstanceOf(ComeToAction.class, MessageCodec.decode(COME_TO));

        assertEquals(PLAYER, come.player());
        assertEquals(JsonParser.parseString(COME_TO), JsonParser.parseString(MessageCodec.encode(come)));
    }

    private static final String STOP_FOLLOWING =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2M9\",\"action\":\"stop_following\","
                    + "\"args\":{\"player\":\"7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69\"},\"timeout_ms\":5000}";

    @Test
    void decode_readsStopFollowing_andEncodesItBack() {
        StopFollowingAction stop = assertInstanceOf(StopFollowingAction.class, MessageCodec.decode(STOP_FOLLOWING));

        assertEquals(PLAYER, stop.player());
        assertEquals(JsonParser.parseString(STOP_FOLLOWING), JsonParser.parseString(MessageCodec.encode(stop)));
    }

    private static final String PLAY_SOUND =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2M9\",\"action\":\"play_sound\","
                    + "\"args\":{\"sound\":\"bell\"},\"timeout_ms\":5000}";

    @Test
    void decode_readsPlaySound_andEncodesItBack() {
        PlaySoundAction sound = assertInstanceOf(PlaySoundAction.class, MessageCodec.decode(PLAY_SOUND));

        assertEquals("bell", sound.sound());
        assertEquals(JsonParser.parseString(PLAY_SOUND), JsonParser.parseString(MessageCodec.encode(sound)));
    }

    @Test
    void encode_writesInReplyToOnlyForAReply() {
        BridgeMessage reply = new SpeakAction("act_Ab12Cd34", List.of("hi"), 5000,
                Optional.empty(), Optional.empty(), Optional.of(EVENT), Optional.empty(), OptionalInt.empty());

        assertTrue(MessageCodec.encode(reply).contains("\"in_reply_to\":\"" + EVENT + "\""));
    }

    // The meeting_needed and deliver_meeting examples as the shared folder writes them.
    private static final String MEETING_NEEDED =
            "{\"v\":1,\"type\":\"event\",\"event_id\":\"evt_01HZX8K2M9\",\"event\":\"meeting_needed\","
                    + "\"occurred_at\":\"2026-10-18T12:00:00Z\",\"data\":{\"meeting_id\":\"meet_01HZX8K2M9\","
                    + "\"player_name\":\"Luciano\",\"phase\":\"seeds\",\"mood\":\"calm\",\"affinity\":62,"
                    + "\"independence\":40,\"stance\":\"undecided\",\"topics\":[\"opening\",\"status\",\"village\",\"bond\",\"independence\","
                    + "\"closing\"],\"village\":{\"x\":120,\"z\":-340}}}";
    private static final String DELIVER_MEETING =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2M9\",\"action\":\"deliver_meeting\","
                    + "\"args\":{\"meeting_id\":\"meet_01HZX8K2M9\",\"lines\":[\"Sit down, Luciano.\",\"The seeds are up.\"]},"
                    + "\"timeout_ms\":30000}";

    @Test
    void decode_readsMeetingNeededWithItsVillage() {
        MeetingNeededEvent event = (MeetingNeededEvent) MessageCodec.decode(MEETING_NEEDED);

        assertEquals(new Plan.Target(120, -340), event.village());
        assertEquals(6, event.topics().size());
    }

    @Test
    void encode_roundTripsMeetingNeededExample() {
        assertEquals(JsonParser.parseString(MEETING_NEEDED),
                JsonParser.parseString(MessageCodec.encode(MessageCodec.decode(MEETING_NEEDED))));
    }

    @Test
    void encode_omitsVillageWhenTheTalkDoesNotNameIt() {
        MeetingNeededEvent event = new MeetingNeededEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                "meet_01HZX8K2M9", "Ana", Phase.PARTNER, Mood.IRRITATED, 12, 75, Stance.UNDECIDED,
                List.of(Topic.OPENING, Topic.BOND, Topic.CLOSING), null, null, null);

        assertFalse(MessageCodec.encode(event).contains("village"));
    }

    @Test
    void encode_writesThePlayerIdOfAMeetingReplyOnlyWhenKnown() {
        MeetingReplyEvent known = new MeetingReplyEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                "meet_01HZX8K2M9", "Ana", Phase.REGIME, Mood.CALM, 50, 40, Stance.ALLY, "yes", List.of("Sit."), null,
                false, "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
        MeetingReplyEvent unknown = new MeetingReplyEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                "meet_01HZX8K2M9", "Ana", Phase.REGIME, Mood.CALM, 50, 40, Stance.ALLY, "yes", List.of("Sit."), null);

        assertTrue(MessageCodec.encode(known).contains("\"player_uuid\":\"7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69\""));
        assertFalse(MessageCodec.encode(unknown).contains("player_uuid"));
    }

    @Test
    void encode_writesOpenOnlyForTheOpenFloor() {
        MeetingReplyEvent open = new MeetingReplyEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                "meet_01HZX8K2M9", "Ana", Phase.REGIME, Mood.CALM, 50, 40, Stance.ALLY, "you lie",
                List.of("Sit."), null, true);
        MeetingReplyEvent question = new MeetingReplyEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                "meet_01HZX8K2M9", "Ana", Phase.REGIME, Mood.CALM, 50, 40, Stance.ALLY, "yes", List.of("Sit."), null);

        assertTrue(MessageCodec.encode(open).contains("\"open\":true"));
        assertFalse(MessageCodec.encode(question).contains("open"));
    }

    @Test
    void encode_writesTheFormatOnlyWhenItIsNotThePlainOne() {
        MeetingNeededEvent confession = new MeetingNeededEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                "meet_01HZX8K2M9", "Ana", Phase.REGIME, Mood.CALM, 50, 40, Stance.ALLY,
                List.of(Topic.OPENING, Topic.CONFESSION, Topic.CLOSING), null, null, null, null, null, null, null,
                null, null, false, MeetingFormat.CONFESSION);
        MeetingNeededEvent plain = new MeetingNeededEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                "meet_01HZX8K2M9", "Ana", Phase.REGIME, Mood.CALM, 50, 40, Stance.ALLY,
                List.of(Topic.OPENING, Topic.CLOSING), null, null, null);

        assertTrue(MessageCodec.encode(confession).contains("\"format\":\"confession\""));
        assertFalse(MessageCodec.encode(plain).contains("format"));
    }

    @Test
    void encode_writesTraitorOnlyForATraitor() {
        MeetingNeededEvent traitor = new MeetingNeededEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                "meet_01HZX8K2M9", "Ana", Phase.REGIME, Mood.CALM, 50, 40, Stance.DISSIDENT,
                List.of(Topic.OPENING, Topic.CLOSING), null, null, null, null, null, null, null, null, null, true);
        MeetingNeededEvent plain = new MeetingNeededEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                "meet_01HZX8K2M9", "Ana", Phase.REGIME, Mood.CALM, 50, 40, Stance.DISSIDENT,
                List.of(Topic.OPENING, Topic.CLOSING), null, null, null);

        assertTrue(MessageCodec.encode(traitor).contains("\"traitor\":true"));
        assertFalse(MessageCodec.encode(plain).contains("traitor"));
    }

    @Test
    void encode_writesGossipAboutWhenTheTalkGossips() {
        MeetingNeededEvent event = new MeetingNeededEvent("evt_01HZX8K2M9", Instant.parse("2026-10-18T12:00:00Z"),
                "meet_01HZX8K2M9", "Luciano", Phase.SEEDS, Mood.CALM, 62, 40, Stance.UNDECIDED,
                List.of(Topic.OPENING, Topic.GOSSIP, Topic.CLOSING), null, null, "Ana");

        assertTrue(MessageCodec.encode(event).contains("\"gossip_about\":\"Ana\""));
    }

    @Test
    void encode_writesInsultsOptOutOnlyWhenThePlayerOptedOut() {
        NpcSnapshot optedOut = new NpcSnapshot(Phase.SEEDS, Mood.BORED, 37, 63, List.of(), "minecraft:overworld",
                1, 64, 2, ComeAnswer.COMES, true, OptionalInt.empty());

        assertTrue(MessageCodec.encode(chatEvent(Optional.of(optedOut))).contains("\"insults_opt_out\":true"));
        assertFalse(MessageCodec.encode(chatEvent(Optional.of(snapshot()))).contains("insults_opt_out"));
    }

    @Test
    void decode_readsDeliverMeeting_andEncodeRoundTripsIt() {
        DeliverMeetingAction deliver = (DeliverMeetingAction) MessageCodec.decode(DELIVER_MEETING);

        assertEquals("meet_01HZX8K2M9", deliver.meetingId());
        assertEquals(2, deliver.lines().size());
        assertEquals(JsonParser.parseString(DELIVER_MEETING), JsonParser.parseString(MessageCodec.encode(deliver)));
    }

    @Test
    void encode_writesTheSchemeOnlyWhenThePlanExists() {
        PlayerChatEvent withPlan = new PlayerChatEvent(EVENT, Instant.parse("2026-10-18T12:00:00Z"), PLAYER, "Luciano",
                "hi", Addressed.NAME, Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(Scheme.THE_ORDER),
                Optional.empty());

        assertEquals("the_order", JsonParser.parseString(MessageCodec.encode(withPlan)).getAsJsonObject()
                .getAsJsonObject("data").get("scheme").getAsString());
        assertFalse(MessageCodec.encode(chatEvent(Optional.empty())).contains("\"scheme\""));
    }

    @Test
    void encode_writesStanceMinutesAgoWhenPresent() {
        String json = MessageCodec.encode(chatWithStance(Optional.of(12)));

        assertTrue(json.contains("\"stance\":\"dissident\""));
        assertTrue(json.contains("\"stance_minutes_ago\":12"));
    }

    @Test
    void encode_omitsStanceMinutesAgoWhenAbsent() {
        assertFalse(MessageCodec.encode(chatWithStance(Optional.empty())).contains("stance_minutes_ago"));
    }

    @Test
    void decode_meetingNeededAskingTheQuestionWithoutAScheme_isADecodeError() {
        String broken = "{\"v\":1,\"type\":\"event\",\"event_id\":\"evt_01HZX8K2M9\",\"event\":\"meeting_needed\","
                + "\"occurred_at\":\"2026-10-18T12:00:00Z\",\"data\":{\"meeting_id\":\"meet_01HZX8K2M9\","
                + "\"player_name\":\"Luciano\",\"phase\":\"regime\",\"mood\":\"calm\",\"affinity\":71,"
                + "\"independence\":30,\"stance\":\"ally\",\"village\":{\"x\":120,\"z\":-340},"
                + "\"topics\":[\"opening\",\"village\",\"question\",\"closing\"]}}";

        assertThrows(MessageCodec.DecodeException.class, () -> MessageCodec.decode(broken));
    }

    @Test
    void decode_meetingNeededWithATalkThatDoesNotStartWithOpening_isADecodeError() {
        String broken = MEETING_NEEDED.replace(
                "\"topics\":[\"opening\",\"status\",\"village\",\"bond\",\"independence\",\"closing\"]",
                "\"topics\":[\"status\",\"village\",\"closing\"]");

        assertThrows(MessageCodec.DecodeException.class, () -> MessageCodec.decode(broken));
    }

    @Test
    void encode_writesHelloWithItsWorld() {
        String json = MessageCodec.encode(new Hello("0.1.0", "New World-1234567890", "en", "mild"));

        assertTrue(json.contains("\"world\":\"New World-1234567890\""));
        assertTrue(json.contains("\"mod_version\":\"0.1.0\""));
    }

    @Test
    void encode_omitsWorldFromHelloWhenUnknown() {
        assertFalse(MessageCodec.encode(new Hello("0.1.0", null, "en", "mild")).contains("world"));
    }

    @Test
    void decode_readsHelloWithItsWorld() {
        String json = "{\"v\":1,\"type\":\"hello\",\"mod_version\":\"0.1.0\",\"protocol\":1,\"language\":\"en\",\"profanity\":\"mild\","
                + "\"world\":\"New World-1234567890\"}";

        assertEquals(new Hello("0.1.0", "New World-1234567890", "en", "mild"), MessageCodec.decode(json));
    }

    @Test
    void decode_readsHelloWithoutWorldAsNull() {
        String json = "{\"v\":1,\"type\":\"hello\",\"mod_version\":\"0.1.0\",\"protocol\":1,\"language\":\"en\",\"profanity\":\"mild\"}";

        assertEquals(new Hello("0.1.0", null, "en", "mild"), MessageCodec.decode(json));
    }
}
