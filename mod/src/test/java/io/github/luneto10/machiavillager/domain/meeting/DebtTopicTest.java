package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.debt.DebtItem;
import io.github.luneto10.machiavillager.domain.debt.DebtOwed;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.List;
import org.junit.jupiter.api.Test;

class DebtTopicTest {

    private static final int NO_INDEPENDENCE = 0;

    @Test
    void agenda_chargesTheDebtOnlyWhenOneIsOpen() {
        Briefing owing = new Briefing(Phase.SEEDS, true, 50, NO_INDEPENDENCE, Stance.UNDECIDED, false, null,
                new DebtOwed(DebtItem.BREAD, 12, 4));
        Briefing clear = new Briefing(Phase.SEEDS, true, 50, NO_INDEPENDENCE, Stance.UNDECIDED, false, null, null);

        assertTrue(SummonAgenda.build(owing).contains(Topic.DEBT));
        assertFalse(SummonAgenda.build(clear).contains(Topic.DEBT));
    }

    @Test
    void debtTopic_hasNoPooledLineKind() {
        assertTrue(TopicLineKind.of(Topic.DEBT).isEmpty());
    }

    @Test
    void agenda_keepsTheDebtAheadOfTheClosing() {
        Briefing owing = new Briefing(Phase.SEEDS, true, 50, NO_INDEPENDENCE, Stance.UNDECIDED, false, null,
                new DebtOwed(DebtItem.BREAD, 12, 4));

        List<Topic> agenda = SummonAgenda.build(owing);

        assertEquals(Topic.CLOSING, agenda.get(agenda.size() - 1));
        assertTrue(agenda.indexOf(Topic.DEBT) < agenda.size() - 1);
    }
}
