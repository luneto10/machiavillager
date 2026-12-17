package io.github.luneto10.machiavillager.minecraft.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;

class SettingsPayloadTest {

    @Test
    void syncPayload_survivesAWireRoundTrip() {
        SettingsSyncPayload sent = new SettingsSyncPayload("pt-BR", "full", true);
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);

        SettingsSyncPayload.CODEC.encode(buffer, sent);

        assertEquals(sent, SettingsSyncPayload.CODEC.decode(buffer));
    }

    @Test
    void updatePayload_survivesAWireRoundTrip() {
        SettingsUpdatePayload sent = new SettingsUpdatePayload("en", "off");
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);

        SettingsUpdatePayload.CODEC.encode(buffer, sent);

        assertEquals(sent, SettingsUpdatePayload.CODEC.decode(buffer));
    }
}
