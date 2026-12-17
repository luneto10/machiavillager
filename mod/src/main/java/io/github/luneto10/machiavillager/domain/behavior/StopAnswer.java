package io.github.luneto10.machiavillager.domain.behavior;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * What he does when a player asks him to stop following. Only the player he follows can stop him. Pure Java: no
 * Minecraft imports.
 */
public enum StopAnswer {
    /** He stops: the player he follows asked. */
    STOPS,
    /** He is not following anybody, so there is nothing to stop. */
    NOT_FOLLOWING,
    /** He follows someone else; that player's request does not reach him. */
    OTHER_PLAYER;

    /** The answer for this request. {@code following} is the player he follows, or empty when he follows nobody. */
    public static StopAnswer decide(Optional<UUID> following, UUID player) {
        Objects.requireNonNull(following, "following");
        Objects.requireNonNull(player, "player");
        if (following.isEmpty()) {
            return NOT_FOLLOWING;
        }
        return following.get().equals(player) ? STOPS : OTHER_PLAYER;
    }
}
