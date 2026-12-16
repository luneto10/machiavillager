package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.Wire;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MeetingAnswerTest {

    @Test
    void effectTable_matchesTheDesign() {
        assertEquals(6, MeetingAnswer.AGREE.affinityDelta());
        assertEquals(-8, MeetingAnswer.REFUSE.affinityDelta());
        assertEquals(0, MeetingAnswer.UNSURE.affinityDelta());
    }

    @Test
    void refuse_turnsHimIrritated_otherAnswersKeepTheMood() {
        assertEquals(Optional.of(Mood.IRRITATED), MeetingAnswer.REFUSE.moodAfter());
        assertTrue(MeetingAnswer.AGREE.moodAfter().isEmpty());
        assertTrue(MeetingAnswer.UNSURE.moodAfter().isEmpty());
    }

    @Test
    void wireNames_roundTrip() {
        for (MeetingAnswer answer : MeetingAnswer.values()) {
            assertEquals(Optional.of(answer), Wire.parse(MeetingAnswer.class, Wire.name(answer)));
        }
        assertTrue(Wire.parse(MeetingAnswer.class, "maybe").isEmpty());
    }
}
