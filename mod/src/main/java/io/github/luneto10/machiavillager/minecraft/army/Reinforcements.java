package io.github.luneto10.machiavillager.minecraft.army;

import io.github.luneto10.machiavillager.domain.army.ArmyRules;
import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import java.util.concurrent.ThreadLocalRandom;

/**
 * In the Regime and in war the Machiavillager conscripts a new villager now and then, so his army never runs dry. Runs
 * once a second on the server thread; nothing here waits on the network.
 */
public final class Reinforcements {
    private static final int CHECK_EVERY_TICKS = 20;
    private static final int RANK_ROLL_SIDES = 100;

    // Not saved: after a restart the next conscript may come at once, which costs nothing.
    private static long lastTick;

    private Reinforcements() {}

    /** Hooks the server tick. Call once from the entrypoint. */
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % CHECK_EVERY_TICKS == 0) {
                check(server);
            }
        });
    }

    private static void check(MinecraftServer server) {
        Phase phase = StoryData.get(server).progress().phase();
        long interval = ArmyRules.reinforcementInterval(phase);
        long now = server.overworld().getGameTime();
        boolean due = interval > 0 && now - lastTick >= interval;
        if (!due || !ArmyRules.canRecruit(Recruiting.soldiers(server))) {
            return;
        }
        Mob machiavillager = MachiavillagerLookup.find(server).orElse(null);
        if (machiavillager == null || !(machiavillager.level() instanceof ServerLevel level)) {
            return;
        }
        lastTick = now;
        conscript(level, machiavillager, phase);
    }

    // A villager appears at his side and is recruited at once, so it is named like any other recruit.
    private static void conscript(ServerLevel level, Mob machiavillager, Phase phase) {
        Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.CONVERSION);
        villager.snapTo(machiavillager.getX() + 1.5, machiavillager.getY(), machiavillager.getZ() + 1.5, 0, 0);
        Rank rank = ArmyRules.conscriptRank(phase, ThreadLocalRandom.current().nextInt(RANK_ROLL_SIDES));
        // Under a player's reign his new soldiers are rebels: they serve only him, and they cut the reign short.
        boolean rebel = StoryData.get(level.getServer()).throne().heldByPlayer();
        Recruiting.recruit(level, villager, rank, rebel);
    }
}
