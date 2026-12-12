package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.luneto10.machiavillager.domain.lines.LineKind;
import org.junit.jupiter.api.Test;

class TopicLineKindTest {

    @Test
    void eachTopic_speaksItsOwnPooledKind() {
        assertEquals(LineKind.MEETING_OPENING, TopicLineKind.of(Topic.OPENING));
        assertEquals(LineKind.MEETING_STATUS, TopicLineKind.of(Topic.STATUS));
        assertEquals(LineKind.MEETING_VILLAGE, TopicLineKind.of(Topic.VILLAGE));
        assertEquals(LineKind.MEETING_BOND, TopicLineKind.of(Topic.BOND));
        assertEquals(LineKind.MEETING_INDEPENDENCE, TopicLineKind.of(Topic.INDEPENDENCE));
        assertEquals(LineKind.MEETING_CLOSING, TopicLineKind.of(Topic.CLOSING));
    }
}
