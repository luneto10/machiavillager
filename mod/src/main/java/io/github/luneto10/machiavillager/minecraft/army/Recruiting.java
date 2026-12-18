package io.github.luneto10.machiavillager.minecraft.army;

import io.github.luneto10.machiavillager.domain.army.ArmyRules;
import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.ModEntities;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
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

    /** Replaces the villager with a soldier of this rank, unless the army is full. */
    public static Result recruit(ServerLevel level, Villager villager, Rank rank) {
        if (!ArmyRules.canRecruit(soldiers(level.getServer()))) {
            return Result.ARMY_FULL;
        }
        SoldierEntity soldier = ModEntities.SOLDIER.create(level, EntitySpawnReason.CONVERSION);
        soldier.snapTo(villager.getX(), villager.getY(), villager.getZ(), villager.getYRot(), villager.getXRot());
        // The villager's own name carries over; an unnamed one stays unnamed.
        soldier.setCustomName(villager.getCustomName());
        soldier.setCustomNameVisible(villager.getCustomName() != null);
        soldier.setRank(rank);
        villager.discard();
        level.addFreshEntity(soldier);
        // A villager that came with a name keeps it; a nameless one is named by the backend, if it is connected.
        if (villager.getCustomName() == null) {
            BridgeLifecycle.reportSoldierRecruited(soldier.getUUID(), rank);
        }
        return Result.RECRUITED;
    }

    /** Turns the soldier back into a villager, keeping its name. */
    public static void free(ServerLevel level, SoldierEntity soldier) {
        Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.CONVERSION);
        villager.snapTo(soldier.getX(), soldier.getY(), soldier.getZ(), soldier.getYRot(), soldier.getXRot());
        villager.setCustomName(soldier.getCustomName());
        villager.setCustomNameVisible(soldier.getCustomName() != null);
        soldier.discard();
        level.addFreshEntity(villager);
    }
}
