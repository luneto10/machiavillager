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
    GAVE_GIFT("gave_gift");

    private final String wire;

    GameEventKind(String wire) {
        this.wire = wire;
    }

    /** The value written on the wire, such as "hit". */
    public String wire() {
        return wire;
    }
}
