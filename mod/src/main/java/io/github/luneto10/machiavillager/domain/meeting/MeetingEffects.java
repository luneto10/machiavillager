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
    // A refusal of his plan pushes him toward independence by this much; an agreement pulls him back by the same.
    static final int INDEPENDENCE_STEP = 3;
    // 1 real hour per player: pestering him with the same answer cannot move his independence over and over.
    static final long INDEPENDENCE_COOLDOWN_TICKS = 72_000L;

    private MeetingEffects() {}

    /**
     * The relationships after the player's answer, at game time {@code nowTicks}. Affinity moves by the answer's
     * delta and the stance follows it. Independence moves only when the player's last clear answer is a cooldown old.
     */
    public static Relationships afterAnswer(Relationships current, UUID player, MeetingAnswer answer, long nowTicks) {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(answer, "answer");
        Commitment before = current.commitmentOf(player);
        // The stance has its own hysteresis; the affinity is clamped by Relationships itself.
        Commitment next = StanceRules.apply(before, answer, nowTicks);
        int affinity = current.affinityOf(player) + answer.affinityDelta();
        Relationships updated = current.withAffinity(player, affinity).withCommitment(player, next);

        if (!independenceCooledDown(before, nowTicks)) {
            return updated;
        }
        return updated.withIndependence(updated.independence() + independenceStep(answer));
    }

    /** The relationships after the player walked off in the middle of the meeting: a fixed affinity loss. */
    public static Relationships afterRudeExit(Relationships current, UUID player) {
        Objects.requireNonNull(current, "current");
        int lowered = current.affinityOf(player) - MeetingRules.RUDE_EXIT_AFFINITY_LOSS;
        return current.withAffinity(player, lowered);
    }

    // Never answered, or the last clear answer is at least the cooldown old. The saved tick is the per-player timer.
    private static boolean independenceCooledDown(Commitment before, long nowTicks) {
        return before.answeredTick() == Commitment.NEVER
                || nowTicks - before.answeredTick() >= INDEPENDENCE_COOLDOWN_TICKS;
    }

    private static int independenceStep(MeetingAnswer answer) {
        return switch (answer) {
            case REFUSE -> INDEPENDENCE_STEP;
            case AGREE -> -INDEPENDENCE_STEP;
            case UNSURE -> 0;
        };
    }
}
