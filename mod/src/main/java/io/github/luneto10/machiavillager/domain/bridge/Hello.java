package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.WorldId;
import java.util.Objects;

/**
 * Sent by the mod after connecting. The protocol version is implied: this mod speaks only v1.
 * The world is the save's id; null means the mod does not know it and the field is left out.
 */
public record Hello(String modVersion, String world) implements BridgeMessage {

    /** Null check on the mod version only; its length limit is enforced by the schema. The world is clamped, not refused. */
    public Hello {
        Objects.requireNonNull(modVersion, "mod_version");
        world = WorldId.clamp(world);
    }
}
