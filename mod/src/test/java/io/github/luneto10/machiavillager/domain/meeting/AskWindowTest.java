package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class AskWindowTest {

    @Test
    void endsWithQuestion_onlyWhenTheQuestionIsSecondToLast() {
        assertTrue(AskWindow.endsWithQuestion(
                List.of(Topic.OPENING, Topic.STATUS, Topic.QUESTION, Topic.CLOSING)));
        assertFalse(AskWindow.endsWithQuestion(
                List.of(Topic.OPENING, Topic.QUESTION, Topic.STATUS, Topic.CLOSING)));
        assertFalse(AskWindow.endsWithQuestion(List.of(Topic.OPENING, Topic.STATUS, Topic.CLOSING)));
    }

    @Test
    void elapsed_turnsTrueExactlyAtTheWindowLength() {
        assertFalse(AskWindow.elapsed(AskWindow.ASK_WINDOW_TICKS - 1, AskWindow.ASK_WINDOW_TICKS));
        assertTrue(AskWindow.elapsed(AskWindow.ASK_WINDOW_TICKS, AskWindow.ASK_WINDOW_TICKS));
    }

    @Test
    void windowLengths_areTwentyAndEightSeconds() {
        assertEquals(400, AskWindow.ASK_WINDOW_TICKS);
        assertEquals(160, AskWindow.REPLY_WAIT_TICKS);
    }
}
