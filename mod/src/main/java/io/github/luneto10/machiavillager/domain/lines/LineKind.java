package io.github.luneto10.machiavillager.domain.lines;

/**
 * The kinds of spoken line. Bark and hint are an idle bark and a hint about a village, said to one player, so they
 * are banded like the rest. Mutter is him talking to himself, so it has no band. Hurt and teleport are his reactions
 * to a player; the meeting kinds are said in a summoned meeting, and MEETING_RUDE is the parting line when the player
 * walks away from it. See {@link #usesBand()}.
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

    /** True for the kinds whose pools are keyed by an affinity band: every kind except mutter, which he says to himself. */
    public boolean usesBand() {
        return switch (this) {
            case MUTTER -> false;
            default -> true;
        };
    }
}
