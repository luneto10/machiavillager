package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.debt.DebtItem;
import io.github.luneto10.machiavillager.domain.debt.RequestAsk;
import io.github.luneto10.machiavillager.domain.story.Phase;
import org.junit.jupiter.api.Test;

class RequestChoiceTest {
    private static final double FIRST = 0.0;
    private static final double LAST = 0.999;

    @Test
    void seedsAndPartnerAskForFood() {
        assertEquals(new RequestAsk(DebtItem.BREAD, 10), RequestChoice.pick(Phase.SEEDS, () -> FIRST));
        assertEquals(new RequestAsk(DebtItem.WHEAT, 16), RequestChoice.pick(Phase.SEEDS, () -> LAST));
        assertEquals(new RequestAsk(DebtItem.BREAD, 10), RequestChoice.pick(Phase.PARTNER, () -> FIRST));
    }

    @Test
    void proposalAsksForEmeraldsOrGold() {
        assertEquals(new RequestAsk(DebtItem.EMERALD, 8), RequestChoice.pick(Phase.PROPOSAL, () -> FIRST));
        assertEquals(new RequestAsk(DebtItem.GOLD_INGOT, 4), RequestChoice.pick(Phase.PROPOSAL, () -> LAST));
    }

    @Test
    void regimeAndWarAskForIronCoalOrBeef() {
        assertEquals(new RequestAsk(DebtItem.IRON_INGOT, 8), RequestChoice.pick(Phase.REGIME, () -> FIRST));
        assertEquals(new RequestAsk(DebtItem.COAL, 16), RequestChoice.pick(Phase.WAR, () -> 0.5));
        assertEquals(new RequestAsk(DebtItem.COOKED_BEEF, 6), RequestChoice.pick(Phase.REGIME, () -> LAST));
    }

    @Test
    void everyItemHasItsAmount() {
        for (DebtItem item : DebtItem.values()) {
            assertTrue(RequestChoice.amountOf(item) > 0);
        }
        assertEquals(10, RequestChoice.amountOf(DebtItem.BREAD));
    }

    @Test
    void anAmountOutsideOneToSixtyFourIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new RequestAsk(DebtItem.BREAD, 0));
        assertThrows(IllegalArgumentException.class, () -> new RequestAsk(DebtItem.BREAD, 65));
    }
}
