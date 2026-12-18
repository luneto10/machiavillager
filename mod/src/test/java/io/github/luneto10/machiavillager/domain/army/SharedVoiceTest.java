package io.github.luneto10.machiavillager.domain.army;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SharedVoiceTest {
    @Test
    void onlyOneSpeakerPerPause() {
        SharedVoice voice = new SharedVoice(100);

        assertTrue(voice.tryTake(0));
        assertFalse(voice.tryTake(0));
        assertFalse(voice.tryTake(99));
        assertTrue(voice.tryTake(100));
    }
}
