package io.github.luneto10.machiavillager.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * A value the schema cannot judge (a uuid, a timestamp, an enum name, a record rule) must end as a DecodeException in
 * every message type, never as another exception: the bridge reader only catches that one. These tests go through
 * {@link MessageCodec#toDomain}, which skips the schema, so they check the net under it.
 */
class MessageCodecDecodeErrorsTest {
    // The keys that pick the message kind: breaking one changes which fields are expected, which is not this test.
    private static final Set<String> DISCRIMINATORS = Set.of("type", "action", "event", "status");
    private static final Set<String> UUID_KEYS = Set.of("player", "to", "player_uuid");
    private static final Set<String> ENUM_KEYS = Set.of(
            "phase", "mood", "stance", "scheme", "kind", "answer", "op", "addressed", "if_asked_to_come", "code");
    private static final List<String> BAD_VALUES = List.of("not-a-uuid", "2026-02-30T12:00:00Z", "BOGUS", "");

    @Test
    void everyBrokenStringValue_endsAsADecodeExceptionOrDecodes_inEveryExample() throws IOException {
        int tried = 0;
        for (Path example : ProtocolContractTest.validExamples()) {
            String original = Files.readString(example);
            for (List<Object> path : stringLeaves(JsonParser.parseString(original))) {
                if (DISCRIMINATORS.contains(lastKey(path))) {
                    continue;
                }
                for (String bad : BAD_VALUES) {
                    JsonObject root = JsonParser.parseString(original).getAsJsonObject();
                    set(root, path, bad);
                    tried++;
                    // Decoding may succeed (a free text field) or fail; only another exception type is a failure.
                    try {
                        MessageCodec.toDomain(root);
                    } catch (MessageCodec.DecodeException expected) {
                        // The one exception the bridge reader catches.
                    }
                }
            }
        }
        assertTrue(tried > 0, "the examples should give something to break");
    }

    @Test
    void aMalformedUuid_isADecodeException_inEveryMessageThatCarriesOne() throws IOException {
        int checked = breakEachExample(UUID_KEYS, "not-a-uuid");

        assertTrue(checked >= 4, "come_to, speak private, suggest_relationship and player_chat carry a uuid");
    }

    @Test
    void aMalformedTimestamp_isADecodeException_inEveryEvent() throws IOException {
        int checked = breakEachExample(Set.of("occurred_at"), "2026-02-30T12:00:00Z");

        assertTrue(checked >= 5, "dev_model, lines_needed, meeting_needed, meeting_reply and player_chat are events");
    }

    @Test
    void anUnknownEnumName_isADecodeException_inEveryMessageThatCarriesOne() throws IOException {
        int checked = breakEachExample(ENUM_KEYS, "BOGUS");

        assertTrue(checked >= 10, "enum fields sit in many messages");
    }

    @Test
    void anUnknownTopic_isADecodeException() throws IOException {
        JsonObject root = example("event_meeting_needed");
        root.getAsJsonObject("data").getAsJsonArray("topics").set(1, new JsonPrimitive("BOGUS"));

        assertThrows(MessageCodec.DecodeException.class, () -> MessageCodec.toDomain(root));
    }

    @Test
    void aBrokenDevModelRule_isADecodeException() throws IOException {
        JsonObject setWithoutModel = example("event_dev_model_set");
        setWithoutModel.getAsJsonObject("data").remove("model");
        JsonObject resetWithModel = example("event_dev_model_reset");
        resetWithModel.getAsJsonObject("data").addProperty("model", "groq:x");

        assertThrows(MessageCodec.DecodeException.class, () -> MessageCodec.toDomain(setWithoutModel));
        assertThrows(MessageCodec.DecodeException.class, () -> MessageCodec.toDomain(resetWithModel));
    }

    @Test
    void aBrokenMeetingNeededRule_isADecodeException() throws IOException {
        JsonObject root = example("event_meeting_needed");
        JsonArray topics = new JsonArray();
        topics.add("status");
        topics.add("closing");
        root.getAsJsonObject("data").add("topics", topics);

        assertThrows(MessageCodec.DecodeException.class, () -> MessageCodec.toDomain(root));
    }

    @Test
    void aMessageTheSchemaAndTheDomainBothAccept_stillDecodes() throws IOException {
        for (Path example : ProtocolContractTest.validExamples()) {
            JsonObject root = JsonParser.parseString(Files.readString(example)).getAsJsonObject();

            assertEquals(MessageCodec.decode(root.toString()), MessageCodec.toDomain(root), example.toString());
        }
    }

    // Sets the value at every leaf named by one of the keys, one leaf at a time, and expects a DecodeException each
    // time. Returns how many examples had such a leaf, so a renamed key cannot make the test pass by checking nothing.
    private static int breakEachExample(Set<String> keys, String bad) throws IOException {
        int examplesChecked = 0;
        for (Path example : ProtocolContractTest.validExamples()) {
            String original = Files.readString(example);
            boolean any = false;
            for (List<Object> path : stringLeaves(JsonParser.parseString(original))) {
                if (!keys.contains(lastKey(path))) {
                    continue;
                }
                JsonObject root = JsonParser.parseString(original).getAsJsonObject();
                set(root, path, bad);
                assertThrows(MessageCodec.DecodeException.class, () -> MessageCodec.toDomain(root),
                        example.getFileName() + " " + path);
                any = true;
            }
            examplesChecked += any ? 1 : 0;
        }
        assertFalse(examplesChecked == 0);
        return examplesChecked;
    }

    private static JsonObject example(String name) throws IOException {
        Path file = ProtocolContractTest.validExamples().stream()
                .filter(path -> path.getFileName().toString().equals(name + ".json"))
                .findFirst()
                .orElseThrow();
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private static Object lastKey(List<Object> path) {
        return path.get(path.size() - 1);
    }

    private static List<List<Object>> stringLeaves(JsonElement root) {
        List<List<Object>> out = new ArrayList<>();
        walk(root, new ArrayList<>(), out);
        return out;
    }

    // A path is the keys and array indexes from the root down to one string.
    private static void walk(JsonElement node, List<Object> path, List<List<Object>> out) {
        if (node.isJsonObject()) {
            node.getAsJsonObject().entrySet().forEach(entry -> walk(entry.getValue(), with(path, entry.getKey()), out));
        } else if (node.isJsonArray()) {
            JsonArray array = node.getAsJsonArray();
            for (int index = 0; index < array.size(); index++) {
                walk(array.get(index), with(path, index), out);
            }
        } else if (node.isJsonPrimitive() && node.getAsJsonPrimitive().isString()) {
            out.add(List.copyOf(path));
        }
    }

    private static List<Object> with(List<Object> path, Object step) {
        List<Object> next = new ArrayList<>(path);
        next.add(step);
        return next;
    }

    private static void set(JsonElement root, List<Object> path, String value) {
        JsonElement node = root;
        for (Object step : path.subList(0, path.size() - 1)) {
            node = step instanceof String key ? node.getAsJsonObject().get(key) : node.getAsJsonArray().get((Integer) step);
        }
        if (lastKey(path) instanceof String key) {
            node.getAsJsonObject().addProperty(key, value);
        } else {
            node.getAsJsonArray().set((Integer) lastKey(path), new JsonPrimitive(value));
        }
    }
}
