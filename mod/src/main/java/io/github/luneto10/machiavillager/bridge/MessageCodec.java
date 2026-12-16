package io.github.luneto10.machiavillager.bridge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import io.github.luneto10.machiavillager.domain.bridge.BridgeMessage;
import io.github.luneto10.machiavillager.domain.bridge.ProtocolRules;
import java.time.DateTimeException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * JSON adapter for the bridge protocol. The schema decides whether a message is valid; Gson then maps a valid
 * message onto the domain records. Encoding writes the shapes the schema accepts. The mapping itself lives in
 * {@link MessageDecoder} and {@link MessageEncoder}; this class is the one public door.
 */
public final class MessageCodec {

    /** Thrown when a wire message breaks a rule. The message names the first broken rule. */
    public static final class DecodeException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        /** Creates the exception with a message that names the broken rule. */
        public DecodeException(String message) {
            super(message);
        }
    }

    // Loaded once: the schema is the same for every message. Failing here stops a broken build at startup.
    private static final SchemaValidator SCHEMA = new SchemaValidator();

    private MessageCodec() {}

    /** Validates one wire message against the schema, then maps it. Throws {@link DecodeException} on a broken rule. */
    public static BridgeMessage decode(String json) {
        List<String> errors = SCHEMA.errors(json);
        if (!errors.isEmpty()) {
            throw new DecodeException(errors.get(0));
        }
        return toDomain(JsonParser.parseString(json).getAsJsonObject());
    }

    // The schema cannot judge a record rule, a uuid or a timestamp; a broken one is a decode error for every
    // message type, never a crash of the reader. Package-private so a test can reach it without the schema.
    static BridgeMessage toDomain(JsonObject object) {
        try {
            return MessageDecoder.decode(object);
        } catch (IllegalArgumentException | DateTimeException | JsonParseException broken) {
            throw new DecodeException(broken.getMessage());
        }
    }

    /**
     * The request id of a refused action, read from raw JSON when the full decode failed. Returns the id only when
     * the message is an action with a well-formed id, so the refusal can name it. Never throws.
     */
    public static Optional<String> peekActionRequestId(String json) {
        try {
            JsonElement root = JsonParser.parseString(json);
            return root.isJsonObject() ? actionRequestId(root.getAsJsonObject()) : Optional.empty();
        } catch (JsonParseException | IllegalStateException | ClassCastException e) {
            // Not JSON at all: nothing to name, so the caller falls back to a bad_message error.
            return Optional.empty();
        }
    }

    /** Writes one message as JSON. Always writes v and type; omits optional fields that are absent. */
    public static String encode(BridgeMessage message) {
        Objects.requireNonNull(message, "message");
        return MessageEncoder.encode(message);
    }

    private static Optional<String> actionRequestId(JsonObject object) {
        JsonElement type = object.get("type");
        JsonElement requestId = object.get("request_id");
        // Missing or non-string fields cannot name an action, so they are not echoed back.
        if (type == null || requestId == null || !isString(type) || !isString(requestId)) {
            return Optional.empty();
        }
        if (!"action".equals(type.getAsString())) {
            return Optional.empty();
        }
        String candidate = requestId.getAsString();
        return ProtocolRules.ACTION_ID.matcher(candidate).matches() ? Optional.of(candidate) : Optional.empty();
    }

    private static boolean isString(JsonElement element) {
        return element.isJsonPrimitive() && element.getAsJsonPrimitive().isString();
    }
}
