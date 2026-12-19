package io.github.luneto10.machiavillager.minecraft.story;

/**
 * How fast the story clock runs, for testing a whole campaign in minutes. A dev setting, kept in memory only: a
 * restart goes back to real time, so a forgotten speed never reaches a real game.
 */
public final class StorySpeed {
    public static final int REAL_TIME = 1;
    public static final int MAX = 600;

    // Written by a command on the server thread, read by the story clock on the same thread.
    private static int factor = REAL_TIME;

    private StorySpeed() {}

    /** How many story seconds pass for every real second. */
    public static int get() {
        return factor;
    }

    public static void set(int value) {
        factor = Math.clamp(value, REAL_TIME, MAX);
    }
}
