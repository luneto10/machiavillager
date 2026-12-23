package io.github.luneto10.machiavillager.minecraft.gazette;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.luneto10.machiavillager.domain.book.GazettePages;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.minecraft.npc.Gazette;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Puts the latest Gazette on a lectern with a sign beside the village bell. It only writes to empty ground or to its
 * own blocks, so no player build is overwritten. A broken lectern comes back with the next edition. Server thread only.
 */
public final class Newsstand {
    private static final int CHECK_EVERY_TICKS = 100;
    // The plan keeps the village's structure position; its bell is within this many blocks.
    private static final int BELL_SEARCH_RADIUS = 64;
    private static final int[] DISTANCES = {3, 2, 4};
    private static final int[] HEIGHTS = {0, -1, 1, -2};

    private Newsstand() {}

    /** Hooks the server tick. Call once from the entrypoint. */
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % CHECK_EVERY_TICKS == 0) {
                deliver(server);
            }
        });
    }

    /** Places a waiting edition when he rules and his village is loaded. */
    public static void deliver(MinecraftServer server) {
        GazetteData data = GazetteData.get(server);
        StoryData story = StoryData.get(server);
        Phase phase = story.progress().phase();
        if (!data.waiting() || (phase != Phase.REGIME && phase != Phase.WAR)) {
            return;
        }
        Optional<Plan.Target> target = story.plan().flatMap(Plan::target);
        ServerLevel level = server.overworld();
        if (target.isEmpty() || !loaded(level, target.get().x(), target.get().z())) {
            return;
        }
        BlockPos surface = level.getHeightmapPos(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                new BlockPos(target.get().x(), 0, target.get().z()));
        level.getPoiManager()
                .findClosest(
                        type -> type.is(PoiTypes.MEETING), surface, BELL_SEARCH_RADIUS, PoiManager.Occupancy.ANY)
                .ifPresent(bell -> place(level, data, bell, story.npcLanguage().orElse(NpcLanguage.ENGLISH)));
    }

    /** Writes the edition beside this bell. False when there is no edition or no free spot; it then keeps waiting. */
    public static boolean place(ServerLevel level, GazetteData data, BlockPos bell, NpcLanguage language) {
        Optional<GazetteData.Edition> edition = data.edition();
        if (edition.isEmpty()) {
            return false;
        }
        Optional<BlockPos> lectern = data.lectern().filter(at -> usable(level, at));
        if (lectern.isEmpty()) {
            lectern = findSpot(level, bell);
        }
        if (lectern.isEmpty()) {
            return false;
        }
        BlockPos at = lectern.get();
        Direction facing = facing(at, bell);
        ItemStack book = Gazette.create(
                edition.get().day(), edition.get().number(), edition.get().sections(), language);
        if (!level.getBlockState(at).is(Blocks.LECTERN)) {
            level.setBlock(at, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, facing), Block.UPDATE_ALL);
        }
        BlockState state = level.getBlockState(at);
        if (state.getValue(LecternBlock.HAS_BOOK) && level.getBlockEntity(at) instanceof LecternBlockEntity shelf) {
            shelf.setBook(book);
            shelf.setChanged();
        } else {
            LecternBlock.tryPlaceBook(null, level, at, state, book);
        }
        BlockPos signAt = placeSign(level, data, at, facing, language);
        data.placed(at, signAt);
        return true;
    }

    // The old sign if it still stands, a new one if the ground beside the lectern is free, otherwise none.
    private static BlockPos placeSign(
            ServerLevel level, GazetteData data, BlockPos lectern, Direction facing, NpcLanguage language) {
        BlockPos at = lectern.relative(facing.getClockWise());
        boolean ours = data.sign().filter(at::equals).isPresent() && level.getBlockState(at).is(Blocks.OAK_SIGN);
        if (!ours && !free(level, at)) {
            return null;
        }
        int rotation = (int) (facing.toYRot() / 22.5F) & 15;
        level.setBlock(
                at,
                Blocks.OAK_SIGN.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, rotation),
                Block.UPDATE_ALL);
        if (level.getBlockEntity(at) instanceof SignBlockEntity sign) {
            sign.updateText(blank -> titled(GazettePages.name(language)), SignTextSlot.FRONT);
        }
        return at;
    }

    // Read through the codec: the title on the second line of an otherwise blank sign.
    private static SignText titled(String title) {
        JsonArray lines = new JsonArray();
        for (String line : new String[] {"", title, "", ""}) {
            lines.add(line);
        }
        JsonObject text = new JsonObject();
        text.add("messages", lines);
        return SignText.CODEC.parse(JsonOps.INSTANCE, text).getOrThrow();
    }

    // Our lectern, empty or holding his paper, or ground that became free again.
    private static boolean usable(ServerLevel level, BlockPos at) {
        if (!loaded(level, at.getX(), at.getZ())) {
            return false;
        }
        if (level.getBlockState(at).is(Blocks.LECTERN)) {
            return level.getBlockEntity(at) instanceof LecternBlockEntity shelf
                    && (shelf.getBook().isEmpty() || Gazette.isHis(shelf.getBook()));
        }
        return free(level, at);
    }

    private static Optional<BlockPos> findSpot(ServerLevel level, BlockPos bell) {
        for (int distance : DISTANCES) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int height : HEIGHTS) {
                    BlockPos at = bell.relative(side, distance).above(height);
                    if (free(level, at) && free(level, at.relative(facing(at, bell).getClockWise()))) {
                        return Optional.of(at);
                    }
                }
            }
        }
        return Optional.empty();
    }

    // The reading side looks back at the bell, where people gather.
    private static Direction facing(BlockPos lectern, BlockPos bell) {
        int dx = bell.getX() - lectern.getX();
        int dz = bell.getZ() - lectern.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    // Air or a plant, never a fluid, on a solid top.
    private static boolean free(ServerLevel level, BlockPos at) {
        if (!loaded(level, at.getX(), at.getZ())) {
            return false;
        }
        BlockState state = level.getBlockState(at);
        return (state.isAir() || state.canBeReplaced())
                && state.getFluidState().isEmpty()
                && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP);
    }

    private static boolean loaded(ServerLevel level, int x, int z) {
        return level.getChunkSource().getChunkNow(x >> 4, z >> 4) != null;
    }
}
