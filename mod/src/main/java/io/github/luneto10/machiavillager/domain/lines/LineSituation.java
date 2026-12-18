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
    DEBTOR_NEAR,
    FAILED_REQUEST_NEAR,
    DELIVERED_REQUEST_NEAR,
    RETURNED_NEAR;

    /**
     * The situation the facts name. A debtor nearby outranks a request that just failed or was delivered, those outrank
     * a despised player, a despised player outranks rain, and rain outranks night; with none of them, the plain NONE
     * pool.
     */
    public static LineSituation pick(
            boolean debtorNear,
            boolean failedRequestNear,
            boolean deliveredRequestNear,
            boolean despisedNear,
            boolean raining,
            boolean night) {
        return pick(debtorNear, failedRequestNear, deliveredRequestNear, false, despisedNear, raining, night);
    }

    /**
     * The same choice with a player who came back after a long absence: a returned player is remarked on after a
     * delivered request, and before a despised player.
     */
    public static LineSituation pick(
            boolean debtorNear,
            boolean failedRequestNear,
            boolean deliveredRequestNear,
            boolean returnedNear,
            boolean despisedNear,
            boolean raining,
            boolean night) {
        if (debtorNear) {
            return DEBTOR_NEAR;
        }
        if (failedRequestNear) {
            return FAILED_REQUEST_NEAR;
        }
        if (deliveredRequestNear) {
            return DELIVERED_REQUEST_NEAR;
        }
        if (returnedNear) {
            return RETURNED_NEAR;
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

    /** Whether a mutter in this situation names the player it speaks to, so the line carries {player}. */
    public boolean namesPlayer() {
        return this == DEBTOR_NEAR || this == FAILED_REQUEST_NEAR || this == DELIVERED_REQUEST_NEAR
                || this == RETURNED_NEAR;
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
