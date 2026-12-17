package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.WorldId;
import java.util.Objects;

/**
 * Sent by the mod after connecting. The protocol version is implied: this mod speaks only v1.
 * The world is the save's id; null means the mod does not know it and the field is left out.
 * The language and profanity are the settings the player chose, as their wire values; null leaves the field out, and
 * the backend uses its default.
 */
public record Hello(String modVersion, String world, String language, String profanity) implements BridgeMessage {

    /** Null check on the mod version only; the world is clamped, not refused. The schema enforces the rest. */
    public Hello {
        Objects.requireNonNull(modVersion, "mod_version");
        world = WorldId.clamp(world);
    }
}
