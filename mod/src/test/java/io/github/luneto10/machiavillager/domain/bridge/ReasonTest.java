package io.github.luneto10.machiavillager.domain.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The wire spellings are a contract with the backend (ADR 0004): they must never change by accident. */
class ReasonTest {

    @Test
    void wireSpellings_matchTheContract() {
        List<String> expected = List.of(
                "npc_unavailable", "busy", "player_offline", "rate_limited", "invalid_lines", "invalid_meeting",
                "invalid_meeting_reply", "refused", "unknown_player", "invalid_delta", "capped", "no_npc", "query_failed",
                "not_following", "invalid_sound", "unknown_item", "forbidden_item", "item_not_in_phase",
                "amount_over_budget");

        assertEquals(expected, Arrays.stream(Reason.values()).map(Reason::wire).toList());
    }
}
