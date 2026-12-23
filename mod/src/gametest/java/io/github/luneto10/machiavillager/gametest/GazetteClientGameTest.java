package io.github.luneto10.machiavillager.gametest;

import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.minecraft.gazette.GazetteData;
import io.github.luneto10.machiavillager.minecraft.gazette.Newsstand;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.LecternScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.Blocks;

/** Takes two pictures: the lectern by the bell, and the open paper. */
public class GazetteClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();

            BlockPos[] lectern = new BlockPos[1];
            Direction[] front = new Direction[1];
            world.getServer().runOnServer(server -> {
                var level = server.overworld();
                BlockPos bell = world.getConnection().getServerPlayer().blockPosition().east(4);
                level.setBlockAndUpdate(bell, Blocks.BELL.defaultBlockState());
                GazetteData data = new GazetteData();
                data.publish(SampleEdition.number(3));
                if (!Newsstand.place(level, data, bell, NpcLanguage.ENGLISH)) {
                    throw new AssertionError("no spot for the lectern");
                }
                lectern[0] = data.lectern().orElseThrow();
                front[0] = level.getBlockState(lectern[0]).getValue(LecternBlock.FACING);
            });

            BlockPos stand = lectern[0].relative(front[0], 2);
            world.getServer().runCommand(
                    "tp @p %d %d %d".formatted(stand.getX(), stand.getY(), stand.getZ()));
            context.waitTicks(20);
            context.getInput().lookAt(lectern[0]);
            context.waitTicks(5);
            context.takeScreenshot("gazette-lectern");

            context.getInput().pressKey(options -> options.keyUse);
            context.waitForScreen(LecternScreen.class);
            context.takeScreenshot("gazette-first-page");
            context.setScreen(() -> null);
        }
    }
}
