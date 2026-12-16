package io.github.luneto10.machiavillager.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.bridge.BridgeError;
import io.github.luneto10.machiavillager.domain.meeting.Topic;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WireTest {

    @Test
    void name_isTheLowercaseConstantName() {
        assertEquals("calm", Wire.name(Mood.CALM));
        assertEquals("unsupported_protocol", Wire.name(BridgeError.Code.UNSUPPORTED_PROTOCOL));
    }

    @Test
    void parse_roundTripsEveryConstant() {
        for (Phase phase : Phase.values()) {
            assertEquals(Optional.of(phase), Wire.parse(Phase.class, Wire.name(phase)));
        }
        for (Topic topic : Topic.values()) {
            assertEquals(Optional.of(topic), Wire.parse(Topic.class, Wire.name(topic)));
        }
    }

    @Test
    void parse_refusesAnyOtherSpellingAndNull() {
        assertTrue(Wire.parse(Phase.class, "SEEDS").isEmpty());
        assertTrue(Wire.parse(Phase.class, "Seeds").isEmpty());
        assertTrue(Wire.parse(Phase.class, " seeds").isEmpty());
        assertTrue(Wire.parse(Phase.class, "nowhere").isEmpty());
        assertTrue(Wire.parse(Phase.class, null).isEmpty());
    }
}
