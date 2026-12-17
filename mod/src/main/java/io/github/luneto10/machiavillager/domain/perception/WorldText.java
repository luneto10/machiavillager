package io.github.luneto10.machiavillager.domain.perception;

import java.util.List;

/**
 * Words the world around him as at most two facts: the place, the time, the weather and the difficulty, then the
 * light where he stands. Pure Java: the reading from the game arrives as a plain snapshot.
 */
public final class WorldText {
    private static final String MINECRAFT_PREFIX = "minecraft:";
    private static final long DAY_LENGTH_TICKS = 24000L;

    private WorldText() {}

    /**
     * The world as the game reads it at his position.
     *
     * @param dimension the dimension id, such as minecraft:overworld
     * @param biome the biome id at his position
     * @param dayTime the overworld clock in ticks; only its position in the day matters
     * @param raining whether it rains here
     * @param thundering whether a thunderstorm is on
     * @param difficulty the difficulty name, such as normal
     * @param light the light level at his position, 0 to 15
     */
    public record Snapshot(
            String dimension,
            String biome,
            long dayTime,
            boolean raining,
            boolean thundering,
            String difficulty,
            int light) {}

    /** At most two facts: the place with the time and weather, then the light where he stands. */
    public static List<String> describe(Snapshot world) {
        String place = "dimension " + plain(world.dimension()) + ", biome " + plain(world.biome())
                + ", " + timeWord(world.dayTime()) + " (tick " + tick(world.dayTime()) + "), "
                + weatherWord(world) + ", difficulty " + plain(world.difficulty());
        return List.of(Facts.fit(place), Facts.fit("light level " + world.light() + " where he stands"));
    }

    // The day is 24000 ticks; the words split it the way the sky does, from sunrise to sunrise.
    private static String timeWord(long dayTime) {
        long tick = tick(dayTime);
        if (tick < 6000) {
            return "morning";
        }
        if (tick < 12000) {
            return "afternoon";
        }
        if (tick < 14000) {
            return "dusk";
        }
        if (tick < 23000) {
            return "night";
        }
        return "dawn";
    }

    private static long tick(long dayTime) {
        return Math.floorMod(dayTime, DAY_LENGTH_TICKS);
    }

    // A thunderstorm also rains; it is named first so the stronger weather wins.
    private static String weatherWord(Snapshot world) {
        if (world.thundering()) {
            return "thunderstorm";
        }
        if (world.raining()) {
            return "rain";
        }
        return "clear weather";
    }

    private static String plain(String id) {
        return id.startsWith(MINECRAFT_PREFIX) ? id.substring(MINECRAFT_PREFIX.length()) : id;
    }
}
