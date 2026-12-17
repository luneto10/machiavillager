package io.github.luneto10.machiavillager.minecraft.settings;

import io.github.luneto10.machiavillager.Machiavillager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * A request from a player to change the NPC settings of the server. The server checks the sender's rights itself
 * before it applies anything. Client to server only.
 */
public record SettingsUpdatePayload(String language, String profanity) implements CustomPacketPayload {
    /** Packet id, shared by the client sender and the server receiver. */
    public static final CustomPacketPayload.Type<SettingsUpdatePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(Machiavillager.MOD_ID, "settings_update"));

    /** Wire format: the language tag, then the profanity wire value. */
    public static final StreamCodec<RegistryFriendlyByteBuf, SettingsUpdatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            SettingsUpdatePayload::language,
            ByteBufCodecs.STRING_UTF8,
            SettingsUpdatePayload::profanity,
            SettingsUpdatePayload::new);

    /** Registers the payload type. Call once from the common entrypoint, before any player joins. */
    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
