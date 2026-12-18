package io.github.luneto10.machiavillager.domain.faction;

import java.util.Optional;

/** Which side of the Emerald Empire a player stands on. Every player starts NEUTRAL. */
public enum Faction {
    NEUTRAL,
    LOYAL,
    RESISTANCE;

    /** The saved name, such as "resistance". */
    public String id() {
        return name().toLowerCase();
    }

    /** The faction with this saved name, or empty when none has it. */
    public static Optional<Faction> fromId(String id) {
        for (Faction faction : values()) {
            if (faction.id().equals(id)) {
                return Optional.of(faction);
            }
        }
        return Optional.empty();
    }
}
