package io.github.luneto10.machiavillager.gametest;

import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.domain.scepter.Throne;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.minecraft.ModEntities;
import io.github.luneto10.machiavillager.minecraft.army.SoldierEntity;
import io.github.luneto10.machiavillager.minecraft.scepter.Scepter;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;

/** Lines up every character and takes one picture per state of the ruler. */
public class SkinClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();

            BlockPos[] centre = new BlockPos[1];
            world.getServer().runOnServer(server -> {
                ServerLevel level = server.overworld();
                BlockPos player = world.getConnection().getServerPlayer().blockPosition();
                centre[0] = player.south(5);
                stand(level, ModEntities.MACHIAVILLAGER.create(level, EntitySpawnReason.COMMAND), player.south(5));
                // The four ranks and a rebel, two on one side of him and three on the other.
                int[] offsets = {-2, -1, 1, 2};
                for (int i = 0; i < offsets.length; i++) {
                    stand(level, soldier(level, Rank.values()[i], false), player.south(5).east(offsets[i]));
                }
                stand(level, soldier(level, Rank.SOLDIER, true), player.south(5).east(3));
            });
            context.waitTicks(30);
            context.getInput().lookAt(centre[0].above());
            context.waitTicks(5);
            context.takeScreenshot("skins-partner");

            world.getServer().runOnServer(server ->
                    StoryData.get(server).setPhase(Phase.REGIME, StoryData.personality(server)));
            context.waitTicks(30);
            context.takeScreenshot("skins-regime");

            world.getServer().runOnServer(server -> Scepter.pass(
                    server,
                    new Throne(world.getConnection().getServerPlayer().getUUID(), server.overworld().getGameTime())));
            context.waitTicks(30);
            context.takeScreenshot("coup-title");
            // The coup puts a title across the screen, over the characters.
            world.getServer().runCommand("title @p clear");
            context.waitTicks(60);
            context.takeScreenshot("skins-deposed");
        }
    }

    private static SoldierEntity soldier(ServerLevel level, Rank rank, boolean rebel) {
        SoldierEntity soldier = ModEntities.SOLDIER.create(level, EntitySpawnReason.COMMAND);
        soldier.setRank(rank);
        if (rebel) {
            soldier.markRebel();
        }
        return soldier;
    }

    // Still and facing north, towards the player.
    private static void stand(ServerLevel level, Mob mob, BlockPos at) {
        mob.setNoAi(true);
        mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
        mob.setYBodyRot(180);
        mob.setYHeadRot(180);
        level.addFreshEntity(mob);
    }
}
