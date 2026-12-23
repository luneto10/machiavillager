package io.github.luneto10.machiavillager.minecraft.look;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.look.Face;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * The face one character shows to the player who receives this. A payload, not synced entity data, because synced
 * data is the same for every client and each player has their own relationship with him.
 */
public record FacePayload(int entityId, int face) implements CustomPacketPayload {
    /** Packet id, shared by the server sender and the client receiver. */
    public static final CustomPacketPayload.Type<FacePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(Machiavillager.MOD_ID, "face"));

    /** Wire format: the entity id and the face's ordinal. */
    public static final StreamCodec<RegistryFriendlyByteBuf, FacePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FacePayload::entityId, ByteBufCodecs.VAR_INT, FacePayload::face, FacePayload::new);

    /** The face this payload carries. */
    public Face value() {
        return Face.values()[face];
    }

    /** Registers the payload type. Call once from the common entrypoint, before any player joins. */
    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
