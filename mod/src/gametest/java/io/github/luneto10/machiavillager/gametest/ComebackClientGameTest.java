package io.github.luneto10.machiavillager.gametest;

import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.minecraft.comeback.ComebackData;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** A rebel asks to join, takes the price and brings it, with real chat and real right clicks. Two pictures. */
public class ComebackClientGameTest implements FabricClientGameTest {
    private static final String MACHI = "@e[type=machiavillager:machiavillager,limit=1]";

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("gamemode survival @p");
            world.getServer().runCommand("execute as @p at @s rotated ~ 0 run summon machiavillager:machiavillager ^ ^ ^3");
            world.getServer().runOnServer(server -> {
                StoryData data = StoryData.get(server);
                data.setPhase(Phase.REGIME, StoryData.personality(server));
                data.setSettings(NpcLanguage.PORTUGUESE_BR, Profanity.MILD);
                data.setFaction(world.getConnection().getServerPlayer().getUUID(), Faction.RESISTANCE);
            });
            context.waitTicks(20);
            context.runOnClient(client -> client.player.connection.sendChat("quero entrar"));
            for (int i = 1; i <= 6; i++) {
                context.waitTicks(60);
                context.takeScreenshot("comeback-offer-" + i);
            }
            context.waitTicks(220);

            context.runOnClient(client -> client.player.connection.sendChat("sim"));
            context.waitTicks(20);
            // Held still only now: his meetings need him awake.
            world.getServer().runCommand("data merge entity " + MACHI + " {NoAI:1b}");
            // Whatever was drawn, hand it over one kind at a time.
            var owed = new java.util.ArrayList<>(world.getServer().computeOnServer(server -> ComebackData.get(server)
                    .of(world.getConnection().getServerPlayer().getUUID())
                    .owed()));
            check(!owed.isEmpty(), "no price was named");
            for (var part : owed) {
                world.getServer().runCommand("item replace entity @p hotbar.0 with " + part.item() + " " + part.count());
                context.waitTicks(10);
                // Stand just north of him, looking south at his body.
                world.getServer().runCommand("execute as @p at " + MACHI + " run tp @s ~ ~ ~-2.2 0 8");
                context.waitTicks(10);
                context.getInput().pressKey(options -> options.keyUse);
                context.waitTicks(10);
            }
            context.takeScreenshot("comeback-back");
            world.getServer().runOnServer(server -> check(
                    StoryData.get(server).standingOf(world.getConnection().getServerPlayer().getUUID())
                            == Faction.LOYAL,
                    "not taken back"));
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
