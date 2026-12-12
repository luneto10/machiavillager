package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MeetingTalkTest {

    @Test
    void fit_dropsBlankLines_andKeepsOrder() {
        assertEquals(List.of("one", "three"), MeetingTalk.fit(List.of("one", "  ", "three")));
    }

    @Test
    void fit_cutsLongLinesToTheContractLimit() {
        String longLine = "a".repeat(MeetingTalk.MAX_LINE + 50);

        assertEquals(MeetingTalk.MAX_LINE, MeetingTalk.fit(List.of(longLine)).get(0).length());
    }

    @Test
    void fit_keepsAtMostSevenLines() {
        List<String> eight = List.of("1", "2", "3", "4", "5", "6", "7", "8");

        assertEquals(MeetingTalk.MAX_TALK, MeetingTalk.fit(eight).size());
    }

    @Test
    void playerText_trimsAndRefusesBlankOrTooLong() {
        assertEquals(Optional.of("yes"), MeetingTalk.playerText("  yes  "));
        assertTrue(MeetingTalk.playerText("   ").isEmpty());
        assertTrue(MeetingTalk.playerText("x".repeat(MeetingTalk.MAX_PLAYER_TEXT + 1)).isEmpty());
    }
}
