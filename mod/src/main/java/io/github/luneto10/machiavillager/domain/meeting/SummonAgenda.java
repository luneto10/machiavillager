package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.ArrayList;
import java.util.List;

/** Builds the topics of one summoned meeting, in order. Pure: the game layer speaks them. */
public final class SummonAgenda {
    public static final int CLOSE_BOND_AFFINITY = 70;
    static final int COLD_BOND_AFFINITY = 30;
    static final int INDEPENDENT_FROM = 30;
    static final int QUESTION_FROM_AFFINITY = 40;

    private SummonAgenda() {}

    /** The topics for this briefing: always opens, always has a status, always closes. */
    public static List<Topic> build(Briefing briefing) {
        List<Topic> agenda = new ArrayList<>();
        agenda.add(Topic.OPENING);
        agenda.add(Topic.STATUS);

        if (briefing.knowsVillage()) {
            agenda.add(Topic.VILLAGE);
        }

        if (briefing.gossipAbout() != null) {
            agenda.add(Topic.GOSSIP);
        }

        if (briefing.debt() != null) {
            agenda.add(Topic.DEBT);
        }

        // A new request is asked only when the player owes him nothing, so the two never share a talk.
        if (briefing.request() != null) {
            agenda.add(Topic.REQUEST);
        }

        // Bond is only worth raising when he is clearly warm or clearly cold.
        if (briefing.affinity() >= CLOSE_BOND_AFFINITY || briefing.affinity() <= COLD_BOND_AFFINITY) {
            agenda.add(Topic.BOND);
        }

        if (briefing.independence() >= INDEPENDENT_FROM) {
            agenda.add(Topic.INDEPENDENCE);
        }

        // The question only once the story reached the proposal, he is warm to them, and they are still undecided.
        // Dissidents are not asked: the plan is secret from them, so the question would name what they cannot know.
        // It also needs his plan and a known village: the question names both, and the village topic must come with it.
        if (briefing.phase().compareTo(Phase.PROPOSAL) >= 0
                && briefing.affinity() >= QUESTION_FROM_AFFINITY
                && briefing.stance() == Stance.UNDECIDED
                && briefing.planReady()
                && briefing.knowsVillage()) {
            agenda.add(Topic.QUESTION);
        }

        agenda.add(Topic.CLOSING);
        return List.copyOf(agenda);
    }
}
