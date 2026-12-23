package io.github.luneto10.machiavillager.gametest;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.scepter.Throne;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.minecraft.ModEntities;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerEntity;
import io.github.luneto10.machiavillager.minecraft.scepter.Scepter;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;

/** One close picture of each face, for each of his outfits. */
public class FaceClientGameTest implements FabricClientGameTest {

    private record Shot(String name, int affinity, Mood mood) {}

    private static final Shot[] SHOTS = {
        new Shot("normal", 50, Mood.CALM),
        new Shot("angry", 10, Mood.CALM),
        new Shot("mocking", 50, Mood.BORED),
        new Shot("suspicious", 30, Mood.CALM),
    };

    // The same character from an angle and from behind, to judge the sides of the skin.
    private static void turnedShots(
            ClientGameTestContext context, TestSingleplayerContext world, MachiavillagerEntity npc, String look) {
        world.getServer().runOnServer(server -> {
            StoryData data = StoryData.get(server);
            data.setRelationships(data.relationships().withAffinity(
                    world.getConnection().getServerPlayer().getUUID(), 50));
            npc.setMood(Mood.CALM);
        });
        for (int yaw : new int[] {145, 0}) {
            world.getServer().runOnServer(server -> turn(npc, yaw));
            context.waitTicks(30);
            context.takeScreenshot("turned-" + look + "-" + yaw);
        }
        world.getServer().runOnServer(server -> turn(npc, 180));
        context.waitTicks(30);
    }

    private static void turn(MachiavillagerEntity npc, int yaw) {
        npc.snapTo(npc.getX(), npc.getY(), npc.getZ(), yaw, 0);
        npc.setYBodyRot(yaw);
        npc.setYHeadRot(yaw);
    }

    private static void shoot(
            ClientGameTestContext context, TestSingleplayerContext world, MachiavillagerEntity npc, String look) {
        for (Shot shot : SHOTS) {
            world.getServer().runOnServer(server -> {
                StoryData data = StoryData.get(server);
                data.setRelationships(data.relationships().withAffinity(
                        world.getConnection().getServerPlayer().getUUID(), shot.affinity()));
                npc.setMood(shot.mood());
            });
            context.waitTicks(30);
            context.takeScreenshot("face-" + look + "-" + shot.name());
        }
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set noon");

            MachiavillagerEntity[] npc = new MachiavillagerEntity[1];
            world.getServer().runOnServer(server -> {
                ServerLevel level = server.overworld();
                var player = world.getConnection().getServerPlayer();
                npc[0] = ModEntities.MACHIAVILLAGER.create(level, EntitySpawnReason.COMMAND);
                npc[0].setNoAi(true);
                npc[0].snapTo(player.getX(), player.getY(), player.getZ() + 1.1, 180, 0);
                npc[0].setYBodyRot(180);
                npc[0].setYHeadRot(180);
                level.addFreshEntity(npc[0]);
            });
            context.waitTicks(30);
            context.getInput().lookAt(npc[0].blockPosition().above());
            context.runOnClient(client -> client.gui.hud.toggle());

            for (Phase phase : new Phase[] {Phase.PARTNER, Phase.REGIME}) {
                world.getServer().runOnServer(server ->
                        StoryData.get(server).setPhase(phase, StoryData.personality(server)));
                shoot(context, world, npc[0], phase.name().toLowerCase(Locale.ROOT));
            }
            turnedShots(context, world, npc[0], "regime");
            world.getServer().runOnServer(server ->
                    StoryData.get(server).setPhase(Phase.PARTNER, StoryData.personality(server)));
            turnedShots(context, world, npc[0], "partner");
            world.getServer().runOnServer(server ->
                    StoryData.get(server).setPhase(Phase.REGIME, StoryData.personality(server)));
            // A player takes the Scepter: the deposed clothes. The coup title covers him, so it is cleared.
            world.getServer().runOnServer(server -> Scepter.pass(
                    server,
                    new Throne(world.getConnection().getServerPlayer().getUUID(), server.overworld().getGameTime())));
            context.waitTicks(30);
            world.getServer().runCommand("title @p clear");
            context.waitTicks(100);
            shoot(context, world, npc[0], "deposed");
            turnedShots(context, world, npc[0], "deposed");
            // Head to toe in each outfit, to see the clothes themselves.
            world.getServer().runOnServer(
                    server -> npc[0].snapTo(npc[0].getX(), npc[0].getY(), npc[0].getZ() + 1.7, 180, 0));
            context.waitTicks(10);
            context.getInput().lookAt(npc[0].blockPosition().above());
            context.waitTicks(30);
            context.takeScreenshot("full-deposed");
            // The Scepter goes back to him; the phase then picks the outfit again.
            world.getServer().runOnServer(server -> Scepter.pass(
                    server, new Throne(null, server.overworld().getGameTime())));
            for (Phase phase : new Phase[] {Phase.REGIME, Phase.PARTNER}) {
                world.getServer().runOnServer(server -> {
                    StoryData.get(server).setPhase(phase, StoryData.personality(server));
                });
                context.waitTicks(30);
                world.getServer().runCommand("title @p clear");
                context.waitTicks(100);
                context.takeScreenshot("full-" + phase.name().toLowerCase(Locale.ROOT));
            }
        }
    }
}
