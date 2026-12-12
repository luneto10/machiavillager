package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import java.util.Locale;
import java.util.Optional;

/**
 * How the player answered his closing question, and what the answer does to him. The effect table is here, so the
 * numbers live in one place. Pure: no world access.
 */
public enum MeetingAnswer {
    /** A clear yes: he warms to the player a little. */
    AGREE(6, null),
    /** A clear no or hostile: he cools toward the player and turns irritated. */
    REFUSE(-8, Mood.IRRITATED),
    /** A question, a joke or off topic: nothing changes. */
    UNSURE(0, null);

    private final int affinityDelta;
    private final Mood moodAfter;

    MeetingAnswer(int affinityDelta, Mood moodAfter) {
        this.affinityDelta = affinityDelta;
        this.moodAfter = moodAfter;
    }

    /** How much his affinity for the player changes; the caller clamps the result. */
    public int affinityDelta() {
        return affinityDelta;
    }

    /** The mood this answer leaves him in, or empty when the mood stays as it was. */
    public Optional<Mood> moodAfter() {
        return Optional.ofNullable(moodAfter);
    }

    /** The spelling on the wire. */
    public String wireName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The answer with this wire name, or empty when there is none. */
    public static Optional<MeetingAnswer> fromWire(String wire) {
        for (MeetingAnswer answer : values()) {
            if (answer.wireName().equals(wire)) {
                return Optional.of(answer);
            }
        }
        return Optional.empty();
    }
}
