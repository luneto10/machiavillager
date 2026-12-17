package io.github.luneto10.machiavillager.domain.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StopAnswerTest {
    private static final UUID FOLLOWED = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");
    private static final UUID OTHER = UUID.fromString("0a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d");

    @Test
    void followedPlayerAsks_stops() {
        assertEquals(StopAnswer.STOPS, StopAnswer.decide(Optional.of(FOLLOWED), FOLLOWED));
    }

    @Test
    void notFollowingAnybody_saysSo() {
        assertEquals(StopAnswer.NOT_FOLLOWING, StopAnswer.decide(Optional.empty(), FOLLOWED));
    }

    @Test
    void someoneElseAsks_isRefused() {
        assertEquals(StopAnswer.OTHER_PLAYER, StopAnswer.decide(Optional.of(FOLLOWED), OTHER));
    }
}
