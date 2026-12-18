package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.debt.DebtItem;
import io.github.luneto10.machiavillager.domain.debt.DebtOwed;
import io.github.luneto10.machiavillager.domain.debt.RequestAsk;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.List;
import org.junit.jupiter.api.Test;

class RequestTopicTest {
    private static final RequestAsk ASK = new RequestAsk(DebtItem.BREAD, 10);
    private static final DebtOwed OWED = new DebtOwed(DebtItem.BREAD, 10, 4);

    @Test
    void aTalkWithARequestAsksForIt() {
        Briefing briefing = new Briefing(Phase.SEEDS, false, 50, 0, Stance.UNDECIDED, false, null, null, ASK);

        assertTrue(SummonAgenda.build(briefing).contains(Topic.REQUEST));
    }

    @Test
    void aPlayerWhoOwesARequestGetsNoNewOne() {
        Briefing briefing = new Briefing(Phase.SEEDS, false, 50, 0, Stance.UNDECIDED, false, null, OWED, null);

        assertFalse(SummonAgenda.build(briefing).contains(Topic.REQUEST));
        assertTrue(SummonAgenda.build(briefing).contains(Topic.DEBT));
    }

    @Test
    void theRequestTopicHasNoPoolAndItsOwnPlace() {
        assertTrue(TopicLineKind.of(Topic.REQUEST).isEmpty());
        assertEquals(List.of(Topic.OPENING, Topic.STATUS, Topic.REQUEST, Topic.CLOSING),
                SummonAgenda.build(new Briefing(Phase.SEEDS, false, 50, 0, Stance.UNDECIDED, false, null, null, ASK)));
    }
}
