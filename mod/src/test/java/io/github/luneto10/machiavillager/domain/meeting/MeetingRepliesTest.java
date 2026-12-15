package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MeetingRepliesTest {
    private static final String MEETING = "meet_0123456789abcdef";
    private static final String LINE = "Good. Then keep up.";

    @Test
    void reply_isKeptOnlyWhileItsMeetingWaits() {
        MeetingReplies replies = new MeetingReplies();

        assertFalse(replies.accept(MEETING, MeetingAnswer.AGREE, LINE));

        replies.expect(MEETING);
        assertTrue(replies.accept(MEETING, MeetingAnswer.AGREE, LINE));
        assertEquals(LINE, replies.take(MEETING).orElseThrow().line());
    }

    @Test
    void reply_forAnotherMeetingIsRefused() {
        MeetingReplies replies = new MeetingReplies();
        replies.expect(MEETING);

        assertFalse(replies.accept("meet_fedcba9876543210", MeetingAnswer.AGREE, LINE));
    }

    @Test
    void reply_isUsedOnce_secondIsRefused() {
        MeetingReplies replies = new MeetingReplies();
        replies.expect(MEETING);
        replies.accept(MEETING, MeetingAnswer.REFUSE, LINE);

        assertFalse(replies.accept(MEETING, MeetingAnswer.REFUSE, "Again."));
        replies.take(MEETING);
        assertTrue(replies.take(MEETING).isEmpty());
    }

    @Test
    void badLine_isRefused() {
        MeetingReplies replies = new MeetingReplies();
        replies.expect(MEETING);

        assertFalse(replies.accept(MEETING, MeetingAnswer.AGREE, "   "));
        assertFalse(replies.accept(MEETING, MeetingAnswer.AGREE, "has {braces}"));
    }

    @Test
    void cancel_refusesALateReply() {
        MeetingReplies replies = new MeetingReplies();
        replies.expect(MEETING);
        replies.cancel(MEETING);

        assertFalse(replies.accept(MEETING, MeetingAnswer.AGREE, LINE));
        assertTrue(replies.take(MEETING).isEmpty());
    }
}
