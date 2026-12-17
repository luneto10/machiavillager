package io.github.luneto10.machiavillager.domain.perception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.perception.WorldText.Snapshot;
import org.junit.jupiter.api.Test;

class WorldTextTest {

    private static Snapshot at(long dayTime) {
        return new Snapshot("minecraft:overworld", "minecraft:plains", dayTime, false, false, "normal", 14);
    }

    private static String timeOf(long dayTime) {
        return WorldText.describe(at(dayTime)).get(0);
    }

    @Test
    void describe_namesThePlaceTimeWeatherAndDifficultyWithoutThePrefix() {
        assertEquals("dimension overworld, biome plains, afternoon (tick 6000), clear weather, difficulty normal",
                timeOf(6000));
    }

    @Test
    void describe_givesTheLightWhereHeStands() {
        assertEquals("light level 14 where he stands", WorldText.describe(at(0)).get(1));
    }

    @Test
    void describe_neverGivesMoreThanTwoFacts() {
        assertTrue(WorldText.describe(at(0)).size() <= 2);
    }

    @Test
    void timeWord_changesAtEachEdgeOfTheDay() {
        assertTrue(timeOf(0).contains("morning (tick 0)"));
        assertTrue(timeOf(5999).contains("morning (tick 5999)"));
        assertTrue(timeOf(6000).contains("afternoon (tick 6000)"));
        assertTrue(timeOf(11999).contains("afternoon (tick 11999)"));
        assertTrue(timeOf(12000).contains("dusk (tick 12000)"));
        assertTrue(timeOf(13999).contains("dusk (tick 13999)"));
        assertTrue(timeOf(14000).contains("night (tick 14000)"));
        assertTrue(timeOf(22999).contains("night (tick 22999)"));
        assertTrue(timeOf(23000).contains("dawn (tick 23000)"));
        assertTrue(timeOf(23999).contains("dawn (tick 23999)"));
    }

    @Test
    void timeWord_wrapsEveryDay() {
        assertTrue(timeOf(24000).contains("morning (tick 0)"));
        assertTrue(timeOf(30000).contains("afternoon (tick 6000)"));
    }

    @Test
    void weather_saysThunderstormThenRainThenClear() {
        Snapshot storm = new Snapshot("minecraft:overworld", "minecraft:plains", 0, true, true, "hard", 4);
        Snapshot rain = new Snapshot("minecraft:overworld", "minecraft:plains", 0, true, false, "hard", 4);
        Snapshot clear = new Snapshot("minecraft:overworld", "minecraft:plains", 0, false, false, "hard", 4);

        assertTrue(WorldText.describe(storm).get(0).contains(", thunderstorm, "));
        assertTrue(WorldText.describe(rain).get(0).contains(", rain, "));
        assertTrue(WorldText.describe(clear).get(0).contains(", clear weather, "));
    }
}
