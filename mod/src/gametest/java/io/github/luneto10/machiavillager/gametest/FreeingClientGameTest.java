package io.github.luneto10.machiavillager.gametest;

import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.minecraft.ModEntities;
import io.github.luneto10.machiavillager.minecraft.army.SoldierEntity;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.npc.villager.Villager;

/** A player gives a soldier a golden apple with a real right click. Takes two pictures. */
public class FreeingClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set noon");
            world.getServer().runOnServer(server ->
                    StoryData.get(server).setPhase(Phase.REGIME, StoryData.personality(server)));
            world.getServer().runCommand("gamemode survival @p");
            world.getServer().runCommand("give @p minecraft:golden_apple 1");
            world.getServer().runCommand(
                    "execute as @p at @s rotated ~ 0 run summon machiavillager:soldier ^ ^ ^2.5 "
                            + "{NoAI:1b,Rotation:[180f,0f],CustomName:\"Brutus\"}");
            context.waitTicks(20);
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                var soldier = server.overworld().getEntities(ModEntities.SOLDIER, entity -> true).getFirst();
                player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                        soldier.getEyePosition());
            });
            context.waitTicks(10);
            context.takeScreenshot("soldier-before");

            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(20);
            context.takeScreenshot("soldier-freed");

            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                var level = server.overworld();
                check(level.getEntities(ModEntities.SOLDIER, entity -> true).isEmpty(), "still a soldier");
                check(!level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(8)).isEmpty(),
                        "no villager");
                check(StoryData.get(server).standingOf(player.getUUID()) == Faction.RESISTANCE, "not resistance");
                check(player.getMainHandItem().isEmpty(), "the apple was not used");
            });
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
