package io.github.luneto10.machiavillager.gametest;

import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.informant.InformantRules;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.minecraft.informant.InformantEntity;
import io.github.luneto10.machiavillager.minecraft.informant.InformantSpot;
import io.github.luneto10.machiavillager.minecraft.informant.InformantSpy;
import io.github.luneto10.machiavillager.minecraft.informant.Suspicion;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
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
                var near = out[0].position().subtract(toHim.scale(6));
                player.teleportTo(near.x, player.getY(), near.z);
            });
            context.waitTicks(3);
            context.getInput().lookAt(out[0].blockPosition().above());
            context.waitTicks(2);
            context.takeScreenshot("informant-caught");

            // No click needed: coming close caught him, he keeps what he heard and runs.
            world.getServer().runOnServer(server -> {
                check(out[0].isCaught(), "coming close did not catch him");
                check(out[0].heard().size() == 1, "caught, he forgot what he heard");
            });
            context.waitTicks(InformantRules.RUN_TICKS - 5);
            context.getInput().lookAt(out[0].blockPosition().above());
            context.waitTicks(8);
            context.takeScreenshot("informant-puff");
            context.waitTicks(10);
            world.getServer().runOnServer(server -> check(out[0].isRemoved(), "he did not vanish"));
            context.takeScreenshot("informant-vanished");

            // A loyal player overheard against him is warned the first time and exposed the second, in Portuguese.
            world.getServer().runOnServer(server ->
                    StoryData.get(server).setSettings(NpcLanguage.PORTUGUESE_BR, io.github.luneto10.machiavillager.domain.language.Profanity.MILD));
            world.getServer().runCommand("execute as @p at @s rotated ~ 0 run summon machiavillager:machiavillager ^ ^ ^5");
            context.waitTicks(10);
            world.getServer().runOnServer(server -> {
                var id = world.getConnection().getServerPlayer().getUUID();
                StoryData data = StoryData.get(server);
                data.setFaction(id, Faction.LOYAL);
                Suspicion.hear(server, id, MeetingAnswer.REFUSE);
                check(data.standingOf(id) == Faction.LOYAL, "exposed by one report");
            });
            context.waitTicks(10);
            context.takeScreenshot("informant-noted");
            world.getServer().runOnServer(server -> {
                var id = world.getConnection().getServerPlayer().getUUID();
                Suspicion.hear(server, id, MeetingAnswer.REFUSE);
                check(StoryData.get(server).standingOf(id) == Faction.RESISTANCE, "not exposed by two reports");
            });
            // He calls the traitor in, says it to their face and takes half of their emeralds.
            world.getServer().runCommand("give @p minecraft:emerald 7");
            context.waitTicks(InformantRules.RUN_TICKS + 420);
            context.takeScreenshot("informant-verdict");
            world.getServer().runOnServer(server -> {
                var inventory = world.getConnection().getServerPlayer().getInventory();
                check(inventory.countItem(net.minecraft.world.item.Items.EMERALD) == 3, "fine not taken");
            });

            // With the Machiavillager in view he does not come.
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                var machi = MachiavillagerLookup.find(server).orElseThrow(() -> new AssertionError("no Machi"));
                player.lookAt(EntityAnchorArgument.Anchor.EYES, machi.getEyePosition());
                check(InformantSpy.send(server, player).isEmpty(), "he came with the Machiavillager in view");
            });
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
