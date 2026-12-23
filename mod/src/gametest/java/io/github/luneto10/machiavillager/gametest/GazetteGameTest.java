package io.github.luneto10.machiavillager.gametest;

import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.minecraft.gazette.GazetteData;
import io.github.luneto10.machiavillager.minecraft.gazette.Newsstand;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;

public class GazetteGameTest {
    private static final BlockPos BELL = new BlockPos(3, 1, 3);

    @GameTest
    public void theEditionGoesOnALecternAndIsRestored(GameTestHelper helper) {
        GazetteData data = village(helper);
        data.publish(SampleEdition.number(1));
        place(helper, data);
        BlockPos lectern = data.lectern().orElseThrow();
        check(helper, lectern, "The Gazette #1");

        helper.getLevel().destroyBlock(lectern, false);
        data.publish(SampleEdition.number(2));
        place(helper, data);

        helper.assertTrue(data.lectern().orElseThrow().equals(lectern), "the lectern came back elsewhere");
        check(helper, lectern, "The Gazette #2");
        helper.succeed();
    }

    @GameTest
    public void aPlayerBuildIsNotOverwritten(GameTestHelper helper) {
        GazetteData data = village(helper);
        data.publish(SampleEdition.number(1));
        place(helper, data);
        BlockPos first = data.lectern().orElseThrow();
        helper.getLevel().setBlockAndUpdate(first, Blocks.DIAMOND_BLOCK.defaultBlockState());

        data.publish(SampleEdition.number(2));
        place(helper, data);

        helper.assertTrue(helper.getLevel().getBlockState(first).is(Blocks.DIAMOND_BLOCK), "a block was replaced");
        helper.assertTrue(!data.lectern().orElseThrow().equals(first), "the paper did not move");
        helper.succeed();
    }

    // A stone floor with a bell on it.
    private static GazetteData village(GameTestHelper helper) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        helper.setBlock(BELL, Blocks.BELL);
        return new GazetteData();
    }

    private static void place(GameTestHelper helper, GazetteData data) {
        helper.assertTrue(
                Newsstand.place(helper.getLevel(), data, helper.absolutePos(BELL), NpcLanguage.ENGLISH),
                "no spot for the lectern");
    }

    private static void check(GameTestHelper helper, BlockPos lectern, String title) {
        helper.assertTrue(
                helper.getLevel().getBlockState(lectern).getValue(LecternBlock.HAS_BOOK), "the lectern has no book");
        helper.assertTrue(
                helper.getLevel().getBlockEntity(lectern) instanceof LecternBlockEntity shelf
                        && shelf.getBook().get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT)
                                .title().raw().equals(title),
                "wrong edition on the lectern");
    }
}
