package io.github.luneto10.machiavillager.domain.meeting;

import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The whole talks of summoned meetings, written by the backend, held until each meeting speaks. Pure: no Minecraft
 * types. Server thread only, like the meetings that use it.
 */
public final class MeetingScripts {
    // Enough for the meetings that can be waiting at once; an answer that is late by then is simply dropped.
    static final int MAX_EXPECTED = 4;
    // Same limit as the wire: a line of the talk holds 1 to 200 characters.
    static final int MAX_LINE_LENGTH = 200;
    private static final String PREFIX = "meet_";
    private static final int ID_BYTES = 8;

    // Lines stay null until the backend's talk for this id has passed every check.
    private record Slot(List<Topic> topics, List<String> lines) {}

    private final Map<String, Slot> slots = new LinkedHashMap<>();

    /** Asks for a talk: remembers the topics it must answer. Past the cap, the oldest waiting id is dropped. */
    public void expect(String meetingId, List<Topic> topics) {
        // Re-asking for the same id starts it over, and must not count twice toward the cap.
        slots.remove(meetingId);
        // Bounded: a backend that never answers cannot make this grow without limit.
        if (slots.size() >= MAX_EXPECTED) {
            slots.remove(slots.keySet().iterator().next());
        }
        slots.put(meetingId, new Slot(List.copyOf(topics), null));
    }

    /**
     * Checks a talk from the backend and stores it when it passes: the id must be waiting and unanswered, there must be
     * one line per requested topic, and every line must be valid. Returns whether it was stored.
     */
    public boolean accept(String meetingId, List<String> lines) {
        Slot slot = slots.get(meetingId);
        // Unknown, expired or already answered ids are refused, so a talk cannot be replaced once it is stored.
        if (slot == null || slot.lines() != null || lines.size() != slot.topics().size()) {
            return false;
        }
        if (!lines.stream().allMatch(MeetingScripts::validLine)) {
            return false;
        }
        slots.put(meetingId, new Slot(slot.topics(), List.copyOf(lines)));
        return true;
    }

    /** The stored talk for this id, removed so it is spoken at most once. Empty when there is none. */
    public Optional<List<String>> take(String meetingId) {
        Slot slot = slots.remove(meetingId);
        return slot == null || slot.lines() == null ? Optional.empty() : Optional.of(slot.lines());
    }

    /** True when the talk for this id was accepted and not taken yet. Read only: the talk stays stored. */
    public boolean isStored(String meetingId) {
        Slot slot = slots.get(meetingId);
        return slot != null && slot.lines() != null;
    }

    /** The talk's line for one topic, or empty when the talk does not match the agenda in size. */
    public static Optional<String> lineAt(List<String> script, int index, int topicCount) {
        // A talk of another size belongs to another agenda, so none of it is used.
        if (script.size() != topicCount || index < 0 || index >= topicCount) {
            return Optional.empty();
        }
        return Optional.of(script.get(index));
    }

    /** A new meeting id: "meet_" plus 16 hex digits, inside the contract's length and character rules. */
    public static String newMeetingId() {
        byte[] bytes = new byte[ID_BYTES];
        ThreadLocalRandom.current().nextBytes(bytes);
        return PREFIX + HexFormat.of().formatHex(bytes);
    }

    // A blank line says nothing, and a long one does not fit the speech. Measured in characters, not UTF-16 units.
    public static boolean validLine(String line) {
        if (line.isBlank() || line.codePointCount(0, line.length()) > MAX_LINE_LENGTH) {
            return false;
        }
        // Braces are the placeholder syntax of the pools, and control characters break the chat line.
        return line.codePoints().noneMatch(code -> code == '{' || code == '}' || Character.isISOControl(code));
    }
}
