package io.github.luneto10.machiavillager.domain.lines;

import io.github.luneto10.machiavillager.domain.Wire;
import java.util.Optional;

/**
 * The world situation a line is picked for: what the surroundings look like when he speaks. NONE is the plain pool,
 * and it is the only situation for the kinds that do not use one. Pure Java: no Minecraft imports.
 */
public enum LineSituation {
    NONE,
    NIGHT,
    RAIN,
    DESPISED_NEAR,
    DEBTOR_NEAR;

    /**
     * The situation the facts name. A debtor nearby outranks a despised player, a despised player outranks rain, and
     * rain outranks night; with none of them, the plain NONE pool.
     */
    public static LineSituation pick(boolean debtorNear, boolean despisedNear, boolean raining, boolean night) {
        if (debtorNear) {
            return DEBTOR_NEAR;
        }
        if (despisedNear) {
            return DESPISED_NEAR;
        }
        if (raining) {
            return RAIN;
        }
        if (night) {
            return NIGHT;
        }
        return NONE;
    }

    /** The lowercase name used on the wire and in saved ids, such as "despised_near". Empty for NONE. */
    public Optional<String> wire() {
        // NONE is the plain pool, so it has no name and is never sent.
        if (this == NONE) {
            return Optional.empty();
        }
        return Optional.of(Wire.name(this));
    }

    /** The situation whose wire name matches exactly, or empty for an unknown or missing name. */
    public static Optional<LineSituation> fromWire(String wire) {
        // NONE has no wire name, so "none" is unknown even though Wire would match the constant.
        return Wire.parse(LineSituation.class, wire).filter(situation -> situation != NONE);
    }
}
