package io.github.luneto10.machiavillager.minecraft.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MeetingAnswersTest {
    private static final UUID PLAYER = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000009");

    @AfterEach
    void closeWindow() {
        MeetingAnswers.close();
    }

    @Test
    void closedWindow_claimsNothing() {
        assertTrue(MeetingAnswers.claim(PLAYER).isEmpty());
    }

    @Test
    void onlyTheWaitedPlayer_canClaim() {
        MeetingAnswers.open(PLAYER, "meet_0123456789abcdef", line -> { });

        assertTrue(MeetingAnswers.claim(OTHER).isEmpty());
        assertTrue(MeetingAnswers.claim(PLAYER).isPresent());
    }

    @Test
    void firstLineWins_laterLinesGoTheNormalWay() {
        List<String> got = new ArrayList<>();
        MeetingAnswers.open(PLAYER, "meet_0123456789abcdef", got::add);

        MeetingAnswers.claim(PLAYER).orElseThrow().accept("yes");
        assertTrue(MeetingAnswers.claim(PLAYER).isEmpty());

        assertEquals(List.of("yes"), got);
    }

    @Test
    void close_endsTheWindow() {
        MeetingAnswers.open(PLAYER, "meet_0123456789abcdef", line -> { });
        MeetingAnswers.close();

        assertTrue(MeetingAnswers.claim(PLAYER).isEmpty());
    }
}
