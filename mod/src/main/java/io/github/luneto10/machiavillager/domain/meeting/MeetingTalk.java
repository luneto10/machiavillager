package io.github.luneto10.machiavillager.domain.meeting;

import java.util.List;
import java.util.Optional;

/**
 * Shapes the text of a meeting_reply event to the contract's limits. Pure: no Minecraft types.
 */
public final class MeetingTalk {
    /** Longest line the contract takes for one spoken line of the talk or the reply. */
    static final int MAX_LINE = 200;
    /** Longest text the contract takes for what the player typed. */
    static final int MAX_PLAYER_TEXT = 256;
    /** Most lines the contract takes in the talk so far. */
    static final int MAX_TALK = 7;

    private MeetingTalk() {}

    /**
     * The lines spoken so far, in order, shaped to the contract: blank lines are dropped, long ones cut to the limit,
     * and at most {@link #MAX_TALK} are kept (the first ones).
     */
    public static List<String> fit(List<String> spoken) {
        return spoken.stream()
                .filter(line -> !line.isBlank())
                .map(line -> cut(line.strip(), MAX_LINE))
                .limit(MAX_TALK)
                .toList();
    }

    /** What the player typed, trimmed, or empty when it is blank or too long for the contract. */
    public static Optional<String> playerText(String typed) {
        String text = typed.strip();
        if (text.isEmpty() || text.codePointCount(0, text.length()) > MAX_PLAYER_TEXT) {
            return Optional.empty();
        }
        return Optional.of(text);
    }

    // Cuts by code points, so a character is never split in half.
    private static String cut(String text, int limit) {
        if (text.codePointCount(0, text.length()) <= limit) {
            return text;
        }
        return text.substring(0, text.offsetByCodePoints(0, limit));
    }
}
