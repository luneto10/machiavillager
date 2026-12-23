package io.github.luneto10.machiavillager.gametest;

import io.github.luneto10.machiavillager.domain.informant.InformantRules;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.minecraft.informant.InformantEntity;
import io.github.luneto10.machiavillager.minecraft.informant.InformantSpot;
import io.github.luneto10.machiavillager.minecraft.informant.InformantSpy;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/** Plays one visit: he arrives unseen, listens, is noticed and caught. Takes three pictures. */
public class InformantClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set noon");

            InformantEntity[] out = new InformantEntity[1];
            world.getServer().runOnServer(server -> {
                var level = server.overworld();
                var player = world.getConnection().getServerPlayer();
                check(InformantSpy.send(server, player).isEmpty(), "he came before the regime");
                // A ring of low walls around the player, so there is something to lean on.
                BlockPos centre = player.blockPosition();
                for (int x = -18; x <= 18; x++) {
                    for (int z = -18; z <= 18; z++) {
                        int ring = Math.max(Math.abs(x), Math.abs(z));
                        if (ring == 15 && Math.floorMod(x + z, 4) < 2) {
                            level.setBlockAndUpdate(centre.offset(x, 0, z), Blocks.OAK_LOG.defaultBlockState());
                        }
                    }
                }
                StoryData.get(server).setPhase(Phase.REGIME, StoryData.personality(server));
                InformantEntity informant = InformantSpy.send(server, player)
                        .orElseThrow(() -> new AssertionError("no spot for him"));
                double distance = informant.distanceTo(player);
                check(distance >= InformantRules.MIN_DISTANCE && distance <= InformantRules.MAX_DISTANCE + 1,
                        "wrong distance " + distance);
                check(!InformantSpot.seenByAnyone(level, informant.position()), "he appeared in view");
                out[0] = informant;
            });
            context.waitTicks(20);

            context.runOnClient(client -> client.player.connection.sendChat("I am not paying that tax."));
            context.waitTicks(20);
            world.getServer().runOnServer(server -> {
                check(out[0].heard().size() == 1, "he did not hear the line");
                check(!out[0].isLeaving(), "he left too soon");
            });

            context.getInput().lookAt(out[0].blockPosition().above());
            context.waitTicks(20);
            context.takeScreenshot("informant-far");

            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                check(out[0].isAlive(), "he vanished while watched");
                var toHim = out[0].position().subtract(player.position()).multiply(1, 0, 1).normalize();
                var near = out[0].position().subtract(toHim.scale(5));
                player.teleportTo(near.x, player.getY(), near.z);
            });
            context.waitTicks(3);
            context.getInput().lookAt(out[0].blockPosition().above());
            context.waitTicks(2);
            context.takeScreenshot("informant-approached");

            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                check(out[0].isLeaving(), "he did not flee");
                out[0].hurtServer(server.overworld(), server.overworld().damageSources().playerAttack(player), 1);
                check(out[0].heard().isEmpty(), "caught, he still remembers");
            });
            context.waitTicks(3);
            context.getInput().lookAt(out[0].blockPosition().above());
            context.waitTicks(2);
            context.takeScreenshot("informant-caught");

            // Looking the other way, he is gone.
            BlockPos[] behind = new BlockPos[1];
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                behind[0] = BlockPos.containing(player.position().scale(2).subtract(out[0].position()));
            });
            context.getInput().lookAt(behind[0].above());
            context.waitTicks(20);
            world.getServer().runOnServer(server -> check(out[0].isRemoved(), "he stayed although nobody looked"));
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
