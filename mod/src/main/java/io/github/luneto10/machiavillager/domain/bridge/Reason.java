package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.Wire;

/**
 * Why the mod refused or failed a request. The spelling on the wire is the constant name in lowercase, so the
 * backend's reason strings and these constants cannot drift apart. Pure Java: no Minecraft imports.
 */
public enum Reason {
    /** He is not loaded, or was removed before he finished. */
    NPC_UNAVAILABLE,
    /** A speech or a meeting already owns him. */
    BUSY,
    /** The named player is not on the server (any more). */
    PLAYER_OFFLINE,
    /** A rate limit or cooldown says not yet. */
    RATE_LIMITED,
    /** A lines batch with an unknown band or too few valid lines. */
    INVALID_LINES,
    /** A meeting talk that is unknown, already answered, or the wrong size. */
    INVALID_MEETING,
    /** A meeting reply that is unknown, late, repeated or bad. */
    INVALID_MEETING_REPLY,
    /** He decided not to do it. */
    REFUSED,
    /** A relationship suggestion for a player who is not online. */
    UNKNOWN_PLAYER,
    /** A relationship suggestion of zero moves nothing. */
    INVALID_DELTA,
    /** A player's relationship budget for this direction is used up. */
    CAPPED,
    /** No Machiavillager is loaded to answer a query from. */
    NO_NPC,
    /** A query failed inside the mod; the items that did answer are not sent. */
    QUERY_FAILED,
    /** A stop-following request for an NPC who is not following anybody. */
    NOT_FOLLOWING,
    /** A sound name the mod does not know. */
    INVALID_SOUND,
    /** An item id the game's registry does not have, or not a namespaced id at all. */
    UNKNOWN_ITEM,
    /** An item he never asks for: a blacklisted one, or a spawn egg. */
    FORBIDDEN_ITEM,
    /** An item that opens in a later phase than the one he is in. */
    ITEM_NOT_IN_PHASE,
    /** An amount above what one request may ask for of that item. */
    AMOUNT_OVER_BUDGET;

    /** The spelling the backend sees. */
    public String wire() {
        return Wire.name(this);
    }
}
