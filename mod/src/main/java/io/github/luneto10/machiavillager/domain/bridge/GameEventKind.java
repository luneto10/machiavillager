package io.github.luneto10.machiavillager.domain.bridge;

/**
 * The short game events the mod reports, so he remembers them. The wire value is the spelling the schema's kind enum
 * uses.
 */
public enum GameEventKind {
    /** A player hit him. */
    HIT("hit"),
    /** A player died. */
    PLAYER_DIED("player_died"),
    /** A player killed him. */
    KILLED_HIM("killed_him"),
    /** A player gave him a pumpkin pie and he accepted it. */
    GAVE_GIFT("gave_gift"),
    /** A player paid part or all of a debt with emeralds. */
    PAID_DEBT("paid_debt"),
    /** A debt ran out unpaid. */
    DEBT_OVERDUE("debt_overdue");

    private final String wire;

    GameEventKind(String wire) {
        this.wire = wire;
    }

    /** The value written on the wire, such as "hit". */
    public String wire() {
        return wire;
    }
}
