package io.github.luneto10.machiavillager.minecraft.settings;

import static io.github.luneto10.machiavillager.minecraft.CommandSupport.OPERATOR;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import io.github.luneto10.machiavillager.domain.settings.SettingsPermission;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.config.MachiavillagerConfig;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The NPC settings of one world. The world saves them; the config file only gives the default for a world that has
 * none yet. Every change goes through {@link #apply}, which runs on the server thread.
 */
public final class ServerSettings {

    /** The language and profanity one world uses. */
    public record Values(NpcLanguage language, Profanity profanity) {}

    private ServerSettings() {}

    /** Registers the payload types, the handler for operators' updates, and the sync on join. */
    public static void register() {
        SettingsSyncPayload.register();
        SettingsUpdatePayload.register();
        ServerPlayNetworking.registerGlobalReceiver(SettingsUpdatePayload.TYPE, ServerSettings::onUpdate);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> syncTo(handler.getPlayer(), server));
    }

    /**
     * This world's values. A world with none yet takes the config default and saves it, so later edits to the file
     * do not change a world that already exists. Server thread.
     */
    public static Values current(MinecraftServer server) {
        StoryData data = StoryData.get(server);
        if (data.npcLanguage().isEmpty() || data.profanity().isEmpty()) {
            data.setSettings(
                    data.npcLanguage().orElse(MachiavillagerConfig.language()),
                    data.profanity().orElse(MachiavillagerConfig.profanity()));
        }
        return new Values(data.npcLanguage().orElseThrow(), data.profanity().orElseThrow());
    }

    /** Saves new values for this world, tells the backend, and sends them to every player. Server thread. */
    public static void apply(MinecraftServer server, NpcLanguage language, Profanity profanity) {
        StoryData.get(server).setSettings(language, profanity);
        BridgeLifecycle.settingsChanged(language, profanity);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncTo(player, server);
        }
    }

    /** Whether this player may change the settings: an operator, or the owner of a singleplayer world. */
    public static boolean canEdit(ServerPlayer player, MinecraftServer server) {
        boolean singleplayerOwner = server.isSingleplayer() && server.isSingleplayerOwner(player.nameAndId());
        return SettingsPermission.canEdit(OPERATOR.test(player.createCommandSourceStack()), singleplayerOwner);
    }

    // Runs on the network thread; the work is posted to the server thread, where the rights are checked again.
    private static void onUpdate(SettingsUpdatePayload payload, ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        MinecraftServer server = context.server();
        server.execute(() -> update(player, server, payload));
    }

    // Server thread. The client's view of the rights is never trusted, so the check repeats here.
    private static void update(ServerPlayer player, MinecraftServer server, SettingsUpdatePayload payload) {
        if (!canEdit(player, server)) {
            Machiavillager.LOGGER.info("settings update refused player={}", player.getPlainTextName());
            return;
        }
        apply(server, NpcLanguage.fromTag(payload.language()), Profanity.fromWire(payload.profanity()));
    }

    // A player without the mod has no channel to send on, so nothing is sent to them.
    private static void syncTo(ServerPlayer player, MinecraftServer server) {
        if (!ServerPlayNetworking.canSend(player, SettingsSyncPayload.TYPE)) {
            return;
        }
        Values values = current(server);
        ServerPlayNetworking.send(player, new SettingsSyncPayload(
                values.language().tag(), values.profanity().wire(), canEdit(player, server)));
    }
}
