package io.github.luneto10.machiavillager;

import io.github.luneto10.machiavillager.minecraft.comeback.Comebacks;
import io.github.luneto10.machiavillager.minecraft.gazette.Newsstand;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.DevCommands;
import io.github.luneto10.machiavillager.minecraft.ModEntities;
import io.github.luneto10.machiavillager.minecraft.ModItems;
import io.github.luneto10.machiavillager.minecraft.config.MachiavillagerConfig;
import io.github.luneto10.machiavillager.minecraft.army.Reinforcements;
import io.github.luneto10.machiavillager.minecraft.informant.InformantSpy;
import io.github.luneto10.machiavillager.minecraft.scepter.Scepter;
import io.github.luneto10.machiavillager.minecraft.debt.DebtDeadlines;
import io.github.luneto10.machiavillager.minecraft.ServerLifecycleLog;
import io.github.luneto10.machiavillager.minecraft.notice.Notices;
import io.github.luneto10.machiavillager.minecraft.npc.NpcRespawn;
import io.github.luneto10.machiavillager.minecraft.settings.ServerSettings;
import io.github.luneto10.machiavillager.minecraft.story.MemoryWipe;
import io.github.luneto10.machiavillager.minecraft.story.PlayerLedgers;
import io.github.luneto10.machiavillager.minecraft.witness.Witnessing;
import io.github.luneto10.machiavillager.minecraft.speech.NpcChatPayload;
import io.github.luneto10.machiavillager.minecraft.look.FacePayload;
import io.github.luneto10.machiavillager.minecraft.look.FacePayload;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entrypoint: runs on both the dedicated server and the client's integrated server. */
public class Machiavillager implements ModInitializer {
	public static final String MOD_ID = "machiavillager";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Machiavillager is plotting. Emerald prices will never recover.");
		MachiavillagerConfig.load(); // before the bridge starts: its hello carries the language and profanity
		ModItems.register(); // the Scepter item
		ModEntities.register(); // first: commands below use the entity type
		ServerLifecycleLog.register();
        BridgeLifecycle.register(); // starts the backend link with the server; off without a token
        NpcRespawn.register(); // death is not a reset: the due respawn is checked every second, bridge or not
        DebtDeadlines.register(); // an unpaid debt past its deadline is checked every second, bridge or not
        Notices.register(); // payload types must exist on both ends before any player joins
        NpcChatPayload.register(); // NPC chat lines: same rule, both ends before any player joins
        FacePayload.register(); // his face per player: same rule, both ends before any player joins
        ServerSettings.register(); // the settings sync and the operators' update: both ends before any player joins
        MemoryWipe.register();
        Scepter.register(); // who holds the Scepter, and the title when it changes hands
        Newsstand.register(); // a Gazette that arrived while the village was unloaded waits for it
        Reinforcements.register(); // in the regime and in war he conscripts villagers now and then
        Comebacks.register(); // a player in the Resistance may ask him for a way back
        InformantSpy.register(); // in the regime and in war the informant listens from a distance
        PlayerLedgers.register(); // join and leave keep each player's ledger, bridge or not
        Witnessing.register(); // kills and broken blocks in his sight, bridge or not
		DevCommands.register();
	}
}
