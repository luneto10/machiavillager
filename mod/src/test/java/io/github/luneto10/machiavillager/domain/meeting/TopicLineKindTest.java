package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.lines.LineKind;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TopicLineKindTest {

    @Test
    void eachTopic_speaksItsOwnPooledKind() {
        assertEquals(Optional.of(LineKind.MEETING_OPENING), TopicLineKind.of(Topic.OPENING));
        assertEquals(Optional.of(LineKind.MEETING_STATUS), TopicLineKind.of(Topic.STATUS));
        assertEquals(Optional.of(LineKind.MEETING_VILLAGE), TopicLineKind.of(Topic.VILLAGE));
        assertEquals(Optional.of(LineKind.MEETING_BOND), TopicLineKind.of(Topic.BOND));
        assertEquals(Optional.of(LineKind.MEETING_INDEPENDENCE), TopicLineKind.of(Topic.INDEPENDENCE));
        assertEquals(Optional.of(LineKind.MEETING_CLOSING), TopicLineKind.of(Topic.CLOSING));
    }

    @Test
    void question_hasNoPool() {
        assertTrue(TopicLineKind.of(Topic.QUESTION).isEmpty());
    }
}
