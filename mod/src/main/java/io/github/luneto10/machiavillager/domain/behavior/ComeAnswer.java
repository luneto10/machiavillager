package io.github.luneto10.machiavillager.domain.behavior;

import java.util.Objects;

/**
 * What he does when a player asks him to come. One rule, used twice: for the player_chat snapshot, so the AI
 * answers in line with it, and again when the come_to action arrives. Pure Java: no Minecraft imports.
 */
public enum ComeAnswer {
    /** He goes: calm, and he cares about the player. */
    COMES,
    /** He stays: not calm, or he does not care enough about the player. */
    REFUSES,
    /** He never crosses a portal for anyone, so another dimension is always a no. */
    OTHER_DIMENSION,
    /** He would go, but he just went to this player; the per-player cooldown is still running. */
    JUST_CAME;

    /**
     * The answer for this request. {@code caresAbout} comes from {@link Relationships#caresAbout};
     * {@code cameRecently} is true while his cooldown for this player runs.
     */
    public static ComeAnswer decide(Mood mood, boolean caresAbout, boolean sameDimension, boolean cameRecently) {
        Objects.requireNonNull(mood, "mood");
        // The dimension comes first: even a friend gets the refusal that says where he is.
        if (!sameDimension) {
            return OTHER_DIMENSION;
        }
        // Not wanting to wins over the cooldown: an irritated refusal stays a refusal.
        if (mood != Mood.CALM || !caresAbout) {
            return REFUSES;
        }
        return cameRecently ? JUST_CAME : COMES;
    }
}
