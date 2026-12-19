package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.List;
import java.util.function.Predicate;

/**
 * Builds the topics of one summoned meeting, in order. Pure: the game layer speaks them. Each optional topic is one
 * row of {@link #RULES}: its place in the talk and when it comes up. A new topic is one new row.
 */
public final class SummonAgenda {
    public static final int CLOSE_BOND_AFFINITY = 70;
    static final int COLD_BOND_AFFINITY = 30;
    static final int INDEPENDENT_FROM = 30;
    static final int QUESTION_FROM_AFFINITY = 40;

    private record Rule(Topic topic, Predicate<Briefing> applies) {}

    // The question needs the proposal, his warmth, an undecided player and a plan at a known village. Dissidents are
    // not asked: the plan is secret from them.
    private static final Predicate<Briefing> ASKS_QUESTION = b -> b.phase().compareTo(Phase.PROPOSAL) >= 0
            && b.affinity() >= QUESTION_FROM_AFFINITY
            && b.stance() == Stance.UNDECIDED
            && b.planReady()
            && b.knowsVillage();

    // Order is the order they are spoken. Opening and closing are always there; the rest are listed here.
    private static final List<Rule> RULES = List.of(
            new Rule(Topic.OPENING, b -> true),
            new Rule(Topic.STATUS, b -> true),
            // Old news once the regime rules, unless the question has to name it.
            new Rule(Topic.VILLAGE, b -> b.knowsVillage()
                    && (b.phase().compareTo(Phase.REGIME) < 0 || ASKS_QUESTION.test(b))),
            new Rule(Topic.GOSSIP, b -> b.gossipAbout() != null),
            new Rule(Topic.DEBT, b -> b.debt() != null),
            // A new request is asked only when nothing is owed, so the two never share a talk.
            new Rule(Topic.REQUEST, b -> b.request() != null),
            // Bond is worth raising only when he is clearly warm or clearly cold.
            new Rule(Topic.BOND, b -> b.affinity() >= CLOSE_BOND_AFFINITY || b.affinity() <= COLD_BOND_AFFINITY),
            new Rule(Topic.INDEPENDENCE, b -> b.independence() >= INDEPENDENT_FROM),
            new Rule(Topic.QUESTION, ASKS_QUESTION),
            new Rule(Topic.CLOSING, b -> true));

    private SummonAgenda() {}

    /** The topics for this briefing, in the order they are spoken. */
    public static List<Topic> build(Briefing briefing) {
        return RULES.stream().filter(rule -> rule.applies().test(briefing)).map(Rule::topic).toList();
    }
}
