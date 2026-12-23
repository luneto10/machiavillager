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
    DEBT_OVERDUE("debt_overdue"),
    /** A player killed a villager he could see. */
    VILLAGER_KILLED("villager_killed", true),
    /** A player killed an iron golem he could see. */
    IRON_GOLEM_KILLED("iron_golem_killed", true),
    /** A player broke blocks near him: the count of one window, reported once it closes. */
    BLOCKS_BROKEN("blocks_broken", true),
    /** A player seized the Scepter and rules in his place. */
    TOOK_SCEPTER("took_scepter"),
    /** A player lost the Scepter again. */
    LOST_SCEPTER("lost_scepter"),
    /** A loyal player was found out and told so. */
    TRAITOR_EXPOSED("traitor_exposed");

    private final String wire;
    private final boolean witnessed;

    GameEventKind(String wire) {
        this(wire, false);
    }

    GameEventKind(String wire, boolean witnessed) {
        this.wire = wire;
        this.witnessed = witnessed;
    }

    /** Whether he saw this happen, so the event carries how many (count), and no debt facts. */
    public boolean witnessed() {
        return witnessed;
    }

    /** The value written on the wire, such as "hit". */
    public String wire() {
        return wire;
    }
}
