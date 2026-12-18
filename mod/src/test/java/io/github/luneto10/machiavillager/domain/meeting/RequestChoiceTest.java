package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.debt.ItemRules;
import io.github.luneto10.machiavillager.domain.debt.RequestAsk;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RequestChoiceTest {
    private static final double FIRST = 0.0;
    private static final double LAST = 0.999;

    @Test
    void seedsAndPartnerAskForFood() {
        assertEquals(new RequestAsk("minecraft:bread", 10), RequestChoice.pick(Phase.SEEDS, () -> FIRST));
        assertEquals(new RequestAsk("minecraft:wheat", 16), RequestChoice.pick(Phase.SEEDS, () -> LAST));
        assertEquals(new RequestAsk("minecraft:bread", 10), RequestChoice.pick(Phase.PARTNER, () -> FIRST));
    }

    @Test
    void proposalAsksForEmeraldsOrGold() {
        assertEquals(new RequestAsk("minecraft:emerald", 8), RequestChoice.pick(Phase.PROPOSAL, () -> FIRST));
        assertEquals(new RequestAsk("minecraft:gold_ingot", 4), RequestChoice.pick(Phase.PROPOSAL, () -> LAST));
    }

    @Test
    void regimeAndWarAskForIronCoalOrBeef() {
        assertEquals(new RequestAsk("minecraft:iron_ingot", 8), RequestChoice.pick(Phase.REGIME, () -> FIRST));
        assertEquals(new RequestAsk("minecraft:coal", 16), RequestChoice.pick(Phase.WAR, () -> 0.5));
        assertEquals(new RequestAsk("minecraft:cooked_beef", 6), RequestChoice.pick(Phase.REGIME, () -> LAST));
    }

    @Test
    void everyRequestIsInsideItsPhaseAndItsBudget() {
        for (Phase phase : Phase.values()) {
            for (double draw : List.of(FIRST, LAST)) {
                RequestAsk ask = RequestChoice.pick(phase, () -> draw);

                assertEquals(Optional.empty(), ItemRules.refusal(ask.item(), ask.amount(), phase));
            }
        }
        assertEquals(10, RequestChoice.amountOf("minecraft:bread"));
    }

    @Test
    void anAmountOutsideOneToSixtyFourIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new RequestAsk("minecraft:bread", 0));
        assertThrows(IllegalArgumentException.class, () -> new RequestAsk("minecraft:bread", 65));
    }
}
