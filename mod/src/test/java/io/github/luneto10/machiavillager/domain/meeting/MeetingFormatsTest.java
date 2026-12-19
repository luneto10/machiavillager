package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MeetingFormatsTest {
    private static Briefing briefing(Phase phase, int affinity, Stance stance) {
        return new Briefing(phase, false, affinity, 0, stance, false, null);
    }

    @Test
    void neverTheSameFormatTwiceInARow() {
        Briefing warm = briefing(Phase.REGIME, 60, Stance.ALLY);

        for (MeetingFormat last : MeetingFormat.values()) {
            for (double draw = 0; draw < 1; draw += 0.05) {
                double fixed = draw;
                assertNotEquals(last, MeetingFormats.pick(warm, List.of(last), () -> fixed));
            }
        }
    }

    @Test
    void aFormatWithoutItsStateIsNeverPicked() {
        // Cold, early, undecided: no gloat (before the regime), no confession (not warm enough), no anecdote.
        Briefing cold = briefing(Phase.SEEDS, 10, Stance.UNDECIDED);
        Set<MeetingFormat> seen = EnumSet.noneOf(MeetingFormat.class);

        for (double draw = 0; draw < 1; draw += 0.01) {
            double fixed = draw;
            seen.add(MeetingFormats.pick(cold, List.of(), () -> fixed));
        }

        assertEquals(EnumSet.of(MeetingFormat.BALANCE, MeetingFormat.INTERROGATION), seen);
    }

    @Test
    void theConfessionIsRareButComesBackOnceItHasWaited() {
        Briefing warm = briefing(Phase.PARTNER, 60, Stance.ALLY);
        Set<MeetingFormat> seen = EnumSet.noneOf(MeetingFormat.class);

        for (double draw = 0; draw < 1; draw += 0.01) {
            double fixed = draw;
            seen.add(MeetingFormats.pick(warm, List.of(MeetingFormat.BALANCE), () -> fixed));
        }

        assertTrue(seen.contains(MeetingFormat.CONFESSION));
    }

    @Test
    void aTenseTalkIsLessOftenFollowedByAnotherTenseOne() {
        Briefing warm = briefing(Phase.REGIME, 60, Stance.ALLY);

        // The confession is tense: it comes less after a tense talk than after a relaxed one.
        assertTrue(shareOfConfession(warm, MeetingFormat.INTERROGATION) < shareOfConfession(warm, MeetingFormat.BALANCE));
    }

    private static double shareOfConfession(Briefing briefing, MeetingFormat last) {
        long hits = 0;
        long total = 0;
        for (double draw = 0; draw < 1; draw += 0.01) {
            double fixed = draw;
            hits += MeetingFormats.pick(briefing, List.of(last), () -> fixed) == MeetingFormat.CONFESSION ? 1 : 0;
            total++;
        }
        return (double) hits / total;
    }

    @Test
    void theFormatSwapsTheStatusPartAndBalanceKeepsIt() {
        List<Topic> agenda = List.of(Topic.OPENING, Topic.STATUS, Topic.BOND, Topic.CLOSING);

        // Only the plain report keeps the bond part: it would end every talk alike.
        assertEquals(List.of(Topic.OPENING, Topic.GLOAT, Topic.CLOSING), MeetingFormat.GLOAT.shape(agenda));
        assertEquals(agenda, MeetingFormat.BALANCE.shape(agenda));
        assertFalse(MeetingFormat.CONFESSION.shape(agenda).contains(Topic.STATUS));
    }
}
