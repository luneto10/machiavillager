package io.github.luneto10.machiavillager.minecraft.story;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class StorySpeedTest {

    @AfterEach
    void backToRealTime() {
        StorySpeed.set(StorySpeed.REAL_TIME);
    }

    @Test
    void speed_isKeptWithinRealTimeAndTheMaximum() {
        StorySpeed.set(60);
        assertEquals(60, StorySpeed.get());

        StorySpeed.set(0);
        assertEquals(StorySpeed.REAL_TIME, StorySpeed.get());

        StorySpeed.set(10_000);
        assertEquals(StorySpeed.MAX, StorySpeed.get());
    }
}
