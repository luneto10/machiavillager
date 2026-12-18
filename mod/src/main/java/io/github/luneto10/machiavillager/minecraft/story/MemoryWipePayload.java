package io.github.luneto10.machiavillager.minecraft.story;

import io.github.luneto10.machiavillager.Machiavillager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * A request from a player to erase his memory of the world. It carries nothing: the server checks the sender's rights
 * itself before it erases anything. Client to server only.
 */
public record MemoryWipePayload() implements CustomPacketPayload {
    /** Packet id, shared by the client sender and the server receiver. */
    public static final CustomPacketPayload.Type<MemoryWipePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(Machiavillager.MOD_ID, "memory_wipe"));

    /** Wire format: no fields. */
    public static final StreamCodec<RegistryFriendlyByteBuf, MemoryWipePayload> CODEC =
            StreamCodec.unit(new MemoryWipePayload());

    /** Registers the payload type. Call once from the common entrypoint, before any player joins. */
    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
