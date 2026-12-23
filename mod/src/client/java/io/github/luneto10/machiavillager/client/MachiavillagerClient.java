package io.github.luneto10.machiavillager.client;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.client.notice.NoticeHud;
import io.github.luneto10.machiavillager.client.settings.ServerSettingsState;
import io.github.luneto10.machiavillager.minecraft.settings.SettingsSyncPayload;
import io.github.luneto10.machiavillager.minecraft.ModEntities;
import io.github.luneto10.machiavillager.minecraft.look.FacePayload;
import io.github.luneto10.machiavillager.minecraft.notice.NoticePayload;
import io.github.luneto10.machiavillager.minecraft.speech.NpcChatPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Client-only entrypoint: never loaded on a dedicated server. */
public class MachiavillagerClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRenderers.register(ModEntities.MACHIAVILLAGER, MachiavillagerRenderer::new);
		EntityRenderers.register(ModEntities.SOLDIER, SoldierRenderer::new);
		EntityRenderers.register(ModEntities.INFORMANT, InformantRenderer::new);

		NoticeHud noticeHud = new NoticeHud();
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, NoticeHud.ID, noticeHud);
		ClientPlayNetworking.registerGlobalReceiver(NoticePayload.TYPE, (payload, context) -> noticeHud.show(payload));

		// NPC lines are chat. A null tag means no indicator bar, like signed chat from a player.
		// Chat is touched only on the client's main thread, so the work is queued there.
		ClientPlayNetworking.registerGlobalReceiver(NpcChatPayload.TYPE, (payload, context) -> Minecraft.getInstance()
				.execute(() -> Minecraft.getInstance().gui.hud.getChat().addPlayerMessage(payload.line(), null, null)));
		// His face is this player's own; it is kept until the connection ends.
		ClientPlayNetworking.registerGlobalReceiver(FacePayload.TYPE, (payload, context) -> Minecraft.getInstance()
				.execute(() -> FaceState.accept(payload.entityId(), payload.value())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> FaceState.clear());
		// The server's settings arrive on join and after each change; they are dropped when the connection ends.
		ClientPlayNetworking.registerGlobalReceiver(SettingsSyncPayload.TYPE, (payload, context) -> ServerSettingsState.accept(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ServerSettingsState.clear());
		Machiavillager.LOGGER.info("Machiavillager client ready.");
	}
}
