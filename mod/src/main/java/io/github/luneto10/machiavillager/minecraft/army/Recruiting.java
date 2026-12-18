package io.github.luneto10.machiavillager.minecraft.army;

import io.github.luneto10.machiavillager.domain.army.ArmyRules;
import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.ModEntities;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.npc.villager.Villager;

/** Turns villagers into soldiers, keeping their name. Server thread only. */
public final class Recruiting {
    /** What came of a recruit attempt. */
    public enum Result {
        RECRUITED,
        ARMY_FULL
    }

    private Recruiting() {}

    /** How many soldiers serve now, in every loaded level. */
    public static int soldiers(MinecraftServer server) {
        int count = 0;
        for (ServerLevel level : server.getAllLevels()) {
            count += level.getEntities(ModEntities.SOLDIER, entity -> true).size();
        }
        return count;
    }

    /** How many soldiers are rebels, in every loaded level. */
    public static int rebels(MinecraftServer server) {
        int count = 0;
        for (ServerLevel level : server.getAllLevels()) {
            count += level.getEntities(ModEntities.SOLDIER, SoldierEntity::isRebel).size();
        }
        return count;
    }

    /** Replaces the villager with a soldier of this rank, unless the army is full. */
    public static Result recruit(ServerLevel level, Villager villager, Rank rank) {
        return recruit(level, villager, rank, false);
    }

    /** Same, and a rebel serves only the Machiavillager, never the player who holds the Scepter. */
    public static Result recruit(ServerLevel level, Villager villager, Rank rank, boolean rebel) {
        if (!ArmyRules.canRecruit(soldiers(level.getServer()))) {
            return Result.ARMY_FULL;
        }
        SoldierEntity soldier = ModEntities.SOLDIER.create(level, EntitySpawnReason.CONVERSION);
        soldier.snapTo(villager.getX(), villager.getY(), villager.getZ(), villager.getYRot(), villager.getXRot());
        // The villager's own name carries over; an unnamed one stays unnamed.
        soldier.setCustomName(villager.getCustomName());
        soldier.setCustomNameVisible(villager.getCustomName() != null);
        soldier.setRank(rank);
        if (rebel) {
            soldier.markRebel();
        }
        villager.discard();
        level.addFreshEntity(soldier);
        // A villager that came with a name keeps it; a nameless one is named by the backend, if it is connected.
        if (villager.getCustomName() == null) {
            BridgeLifecycle.reportSoldierRecruited(soldier.getUUID(), rank);
        }
        return Result.RECRUITED;
    }
}
