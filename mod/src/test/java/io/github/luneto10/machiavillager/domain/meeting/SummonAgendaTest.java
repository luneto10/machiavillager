package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.List;
import org.junit.jupiter.api.Test;

class SummonAgendaTest {
    private static final int NEUTRAL_AFFINITY = 50;
    private static final int NO_INDEPENDENCE = 0;
    private static final int WARM_AFFINITY = 40;

    @Test
    void neutralBriefing_hasOnlyOpeningStatusAndClosing() {
        List<Topic> agenda = SummonAgenda.build(briefing(false, NEUTRAL_AFFINITY, NO_INDEPENDENCE));

        assertEquals(List.of(Topic.OPENING, Topic.STATUS, Topic.CLOSING), agenda);
    }

    @Test
    void everythingOn_hasAllTopicsInOrderExceptTheQuestion() {
        List<Topic> agenda = SummonAgenda.build(
                briefing(true, SummonAgenda.CLOSE_BOND_AFFINITY, SummonAgenda.INDEPENDENT_FROM));

        assertEquals(List.of(Topic.OPENING, Topic.STATUS, Topic.VILLAGE, Topic.BOND,
                Topic.INDEPENDENCE, Topic.CLOSING), agenda);
    }

    @Test
    void bondTriggersAtCloseAndColdThresholds_butNotInBetween() {
        assertTrue(SummonAgenda.build(briefing(false, 70, 0)).contains(Topic.BOND));
        assertTrue(SummonAgenda.build(briefing(false, 30, 0)).contains(Topic.BOND));
        assertFalse(SummonAgenda.build(briefing(false, 50, 0)).contains(Topic.BOND));
    }

    @Test
    void alwaysStartsWithOpeningAndEndsWithClosing() {
        for (boolean knows : new boolean[] {false, true}) {
            for (int affinity : new int[] {0, 30, 50, 70, 100}) {
                for (int independence : new int[] {0, 30, 100}) {
                    List<Topic> agenda = SummonAgenda.build(briefing(knows, affinity, independence));

                    assertEquals(Topic.OPENING, agenda.get(0));
                    assertEquals(Topic.CLOSING, agenda.get(agenda.size() - 1));
                }
            }
        }
    }

    @Test
    void question_comesRightBeforeClosing_whenPhaseAffinityAndStanceAllow() {
        List<Topic> agenda = SummonAgenda.build(briefingAt(Phase.PROPOSAL, WARM_AFFINITY, Stance.UNDECIDED));

        assertEquals(Topic.QUESTION, agenda.get(agenda.size() - 2));
        assertEquals(Topic.CLOSING, agenda.get(agenda.size() - 1));
    }

    @Test
    void question_comesForEveryPhaseFromProposalOnward() {
        for (Phase phase : List.of(Phase.PROPOSAL, Phase.REGIME, Phase.WAR)) {
            assertTrue(SummonAgenda.build(briefingAt(phase, 80, Stance.UNDECIDED)).contains(Topic.QUESTION),
                    () -> phase + " should ask");
        }
    }

    @Test
    void question_staysOutBeforeProposal() {
        for (Phase phase : List.of(Phase.PARTNER, Phase.SEEDS)) {
            assertFalse(SummonAgenda.build(briefingAt(phase, 80, Stance.UNDECIDED)).contains(Topic.QUESTION),
                    () -> phase + " should not ask");
        }
    }

    @Test
    void question_staysOutBelowAffinityThreshold() {
        assertFalse(SummonAgenda.build(briefingAt(Phase.REGIME, SummonAgenda.QUESTION_FROM_AFFINITY - 1,
                Stance.UNDECIDED)).contains(Topic.QUESTION));
        assertTrue(SummonAgenda.build(briefingAt(Phase.REGIME, SummonAgenda.QUESTION_FROM_AFFINITY,
                Stance.UNDECIDED)).contains(Topic.QUESTION));
    }

    @Test
    void question_staysOutForAnAllyOrADissident() {
        // Only the undecided are asked: an ally has already sided, and a dissident must not learn the secret plan.
        for (Stance stance : List.of(Stance.ALLY, Stance.DISSIDENT)) {
            assertFalse(SummonAgenda.build(briefingAt(Phase.REGIME, 90, stance)).contains(Topic.QUESTION),
                    () -> stance + " should not be asked");
        }
    }

    @Test
    void question_staysOutWithoutAPlan() {
        assertFalse(SummonAgenda.build(new Briefing(Phase.REGIME, true, 80, NO_INDEPENDENCE, Stance.UNDECIDED, false, null))
                .contains(Topic.QUESTION));
    }

    @Test
    void question_staysOutWithoutAKnownVillage() {
        assertFalse(SummonAgenda.build(new Briefing(Phase.REGIME, false, 80, NO_INDEPENDENCE, Stance.UNDECIDED, true, null))
                .contains(Topic.QUESTION));
    }

    @Test
    void question_neverAppearsWithoutTheVillageTopic() {
        int questions = 0;
        for (Phase phase : Phase.values()) {
            for (Stance stance : Stance.values()) {
                for (int affinity : new int[] {0, 40, 70, 100}) {
                    for (boolean knows : new boolean[] {false, true}) {
                        for (boolean plan : new boolean[] {false, true}) {
                            List<Topic> agenda = SummonAgenda.build(
                                    new Briefing(phase, knows, affinity, NO_INDEPENDENCE, stance, plan, null));
                            if (agenda.contains(Topic.QUESTION)) {
                                questions++;
                                assertTrue(agenda.contains(Topic.VILLAGE), () -> "question without village: " + agenda);
                            }
                        }
                    }
                }
            }
        }
        assertTrue(questions > 0, "the question should come up in some briefings");
    }

    private static Briefing briefing(boolean knowsVillage, int affinity, int independence) {
        return new Briefing(Phase.SEEDS, knowsVillage, affinity, independence, Stance.UNDECIDED, false, null);
    }

    private static Briefing briefingAt(Phase phase, int affinity, Stance stance) {
        return new Briefing(phase, true, affinity, NO_INDEPENDENCE, stance, true, null);
    }

    @Test
    void theVillageIsOldNewsOnceTheRegimeRules_unlessTheQuestionNeedsIt() {
        // Dissident: no question, so no reason to point at a village he already marched on.
        assertFalse(SummonAgenda.build(briefingAt(Phase.REGIME, NEUTRAL_AFFINITY, Stance.DISSIDENT))
                .contains(Topic.VILLAGE));
        assertFalse(SummonAgenda.build(briefingAt(Phase.WAR, NEUTRAL_AFFINITY, Stance.DISSIDENT))
                .contains(Topic.VILLAGE));
        // Undecided and warm: the question names the village, so it stays.
        List<Topic> asking = SummonAgenda.build(briefingAt(Phase.REGIME, WARM_AFFINITY, Stance.UNDECIDED));
        assertTrue(asking.contains(Topic.QUESTION) && asking.contains(Topic.VILLAGE));
    }

    @Test
    void gossip_comesAfterTheVillageWhenAPlayerIsNamed() {
        Briefing named = new Briefing(Phase.SEEDS, true, NEUTRAL_AFFINITY, NO_INDEPENDENCE, Stance.UNDECIDED, false, "Ana");

        assertEquals(
                List.of(Topic.OPENING, Topic.STATUS, Topic.VILLAGE, Topic.GOSSIP, Topic.CLOSING),
                SummonAgenda.build(named));
    }

    @Test
    void gossip_staysOutWhenNoPlayerIsNamed() {
        assertFalse(SummonAgenda.build(briefing(true, NEUTRAL_AFFINITY, NO_INDEPENDENCE)).contains(Topic.GOSSIP));
    }
}
