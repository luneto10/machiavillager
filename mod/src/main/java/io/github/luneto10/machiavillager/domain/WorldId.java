package io.github.luneto10.machiavillager.domain;

import java.util.Objects;

/** Names one save for the backend, which keeps one memory per world. Pure: no Minecraft types. */
public final class WorldId {

    /** The longest world id the protocol schema accepts. */
    public static final int MAX_LENGTH = 100;

    private WorldId() {}

    /** A "levelName-seed" id such as "New World-1234567890". The name is cut so the whole id fits in 100 characters. */
    public static String of(String levelName, long seed) {
        String suffix = "-" + seed;
        return firstCodePoints(Objects.requireNonNull(levelName, "levelName"), MAX_LENGTH - suffix.length()) + suffix;
    }

    /** The world cut to 100 characters, or null when it is empty or null. Used for values that arrive from outside. */
    public static String clamp(String world) {
        if (world == null || world.isEmpty()) {
            return null;
        }
        return firstCodePoints(world, MAX_LENGTH);
    }

    // Counts code points, as the schema does, so a cut never splits an emoji in half.
    private static String firstCodePoints(String text, int max) {
        return text.codePoints()
                .limit(max)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }
}
