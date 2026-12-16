package io.github.luneto10.machiavillager.domain.lines;

/**
 * The kinds of spoken line. Bark, hint and mutter are the old ones: an idle bark, a hint about a village, and a
 * mutter to himself. Hurt and teleport are his reactions to a player; the meeting kinds are said in a summoned
 * meeting, and MEETING_RUDE is the parting line when the player walks away from it. The reactions and the meeting kinds are keyed by an affinity band, see {@link #usesBand()}.
 */
public enum LineKind {
    BARK,
    HINT,
    MUTTER,
    HURT,
    TELEPORT,
    MEETING_OPENING,
    MEETING_STATUS,
    MEETING_VILLAGE,
    MEETING_BOND,
    MEETING_INDEPENDENCE,
    MEETING_CLOSING,
    MEETING_RUDE;

    /** True for the kinds whose pools are keyed by an affinity band: every kind except bark, hint and mutter. */
    public boolean usesBand() {
        return switch (this) {
            case BARK, HINT, MUTTER -> false;
            default -> true;
        };
    }
}
