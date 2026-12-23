package io.github.luneto10.machiavillager.domain.informant;

import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.behavior.StanceRules;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;

/** What overheard words change. Only a player who stands as loyal has anything to betray. Pure Java. */
public final class SuspicionRules {
    private SuspicionRules() {}

    /**
     * The commitment after one overheard report. It moves like an answer in a meeting, so a loyal player is exposed by
     * the second report against him in a row, never by one. Anyone not standing as loyal is left as they were.
     */
    public static Commitment overheard(Faction standing, Commitment current, MeetingAnswer verdict, long nowTicks) {
        if (standing != Faction.LOYAL) {
            return current;
        }
        // Loyal by deeds with no answer yet: they start on his side, so one report is not enough.
        Commitment before = current.stance() == Stance.UNDECIDED
                ? new Commitment(Stance.ALLY, 0, nowTicks)
                : current;
        return StanceRules.apply(before, verdict, nowTicks);
    }
}
