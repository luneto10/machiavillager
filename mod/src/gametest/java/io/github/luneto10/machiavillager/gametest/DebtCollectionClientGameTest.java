package io.github.luneto10.machiavillager.gametest;

import io.github.luneto10.machiavillager.domain.debt.DebtRules;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.minecraft.Inventories;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.Items;

/** A debt lapses in the regime, then in war. Takes two pictures of him telling the debtor. */
public class DebtCollectionClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set noon");
            world.getServer().runOnServer(server -> StoryData.get(server)
                    .setSettings(NpcLanguage.PORTUGUESE_BR, Profanity.MILD));
            world.getServer().runCommand("gamemode survival @p");
            world.getServer().runCommand("give @p minecraft:bread 5");
            world.getServer().runCommand("execute as @p at @s rotated ~ 0 run summon machiavillager:machiavillager ^ ^ ^5");
            context.waitTicks(20);
            lapse(world, Phase.REGIME, 6);
            context.waitTicks(400);
            context.takeScreenshot("debt-collected");
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                check(Inventories.count(player, Items.BREAD) == 0, "bread not collected");
                var debts = StoryData.get(server).debts();
                check(debts.size() == 1 && debts.getFirst().remaining() == 4, "interest not owed: " + debts);
                StoryData.get(server).setDebts(List.of());
            });

            context.waitTicks(600);
            lapse(world, Phase.WAR, 6);
            context.waitTicks(270);
            context.takeScreenshot("debt-war");
            world.getServer().runOnServer(server -> check(
                    StoryData.get(server).isDefaulter(world.getConnection().getServerPlayer().getUUID()),
                    "not marked"));

            // A loyal player in the same war is only charged, and the third miss makes a deserter of them.
            world.getServer().runOnServer(server -> {
                StoryData data = StoryData.get(server);
                data.setDebts(List.of());
                data.setFaction(world.getConnection().getServerPlayer().getUUID(), Faction.LOYAL);
            });
            context.waitTicks(400);
            world.getServer().runCommand("give @p minecraft:bread 20");
            lapse(world, Phase.WAR, 6);
            context.waitTicks(500);
            context.takeScreenshot("debt-deserter");
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                StoryData data = StoryData.get(server);
                check(!data.isDefaulter(player.getUUID()), "a loyal debtor was marked");
                check(Inventories.count(player, Items.BREAD) == 11, "not charged with interest");
                check(data.standingOf(player.getUUID()) == Faction.RESISTANCE, "did not desert");
            });
        }
    }

    private static void lapse(TestSingleplayerContext world, Phase phase, int owed) {
        world.getServer().runOnServer(server -> {
            StoryData data = StoryData.get(server);
            data.setPhase(phase, StoryData.personality(server));
            var player = world.getConnection().getServerPlayer();
            data.setDebts(List.of(DebtRules.open(
                    1, player.getUUID(), player.getPlainTextName(), "minecraft:bread", owed, 0,
                    server.overworld().getGameTime())));
        });
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
