package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.behavior.StanceRules;
import java.util.Objects;
import java.util.UUID;

/**
 * What a meeting does to what he feels about one player: the effect of an answer and of walking out. Pure: it
 * takes the relationships and returns the new ones, the caller saves them.
 */
public final class MeetingEffects {
    private MeetingEffects() {}

    /** The relationships after the player's answer: affinity moves by the answer's delta and the stance follows it. */
    public static Relationships afterAnswer(Relationships current, UUID player, MeetingAnswer answer) {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(answer, "answer");
        // The stance has its own hysteresis; the affinity is clamped by Relationships itself.
        Commitment next = StanceRules.apply(current.commitmentOf(player), answer);
        int affinity = current.affinityOf(player) + answer.affinityDelta();
        return current.withAffinity(player, affinity).withCommitment(player, next);
    }

    /** The relationships after the player walked off in the middle of the meeting: a fixed affinity loss. */
    public static Relationships afterRudeExit(Relationships current, UUID player) {
        Objects.requireNonNull(current, "current");
        int lowered = current.affinityOf(player) - MeetingRules.RUDE_EXIT_AFFINITY_LOSS;
        return current.withAffinity(player, lowered);
    }
}
