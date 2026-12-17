package io.github.luneto10.machiavillager.minecraft.settings;

import io.github.luneto10.machiavillager.Machiavillager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * The server's NPC settings, sent to each player on join and after every change. {@code canEdit} tells the client
 * whether this player may change them. Server to client only.
 */
public record SettingsSyncPayload(String language, String profanity, boolean canEdit) implements CustomPacketPayload {
    /** Packet id, shared by the server sender and the client receiver. */
    public static final CustomPacketPayload.Type<SettingsSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(Machiavillager.MOD_ID, "settings_sync"));

    /** Wire format: the language tag, the profanity wire value, then the edit flag. */
    public static final StreamCodec<RegistryFriendlyByteBuf, SettingsSyncPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            SettingsSyncPayload::language,
            ByteBufCodecs.STRING_UTF8,
            SettingsSyncPayload::profanity,
            ByteBufCodecs.BOOL,
            SettingsSyncPayload::canEdit,
            SettingsSyncPayload::new);

    /** Registers the payload type. Call once from the common entrypoint, before any player joins. */
    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
