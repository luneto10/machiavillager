package io.github.luneto10.machiavillager.minecraft.perception;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.perception.Facts;
import io.github.luneto10.machiavillager.domain.perception.OreKind;
import io.github.luneto10.machiavillager.domain.perception.OreSearch;
import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import io.github.luneto10.machiavillager.domain.perception.QueryKind;
import io.github.luneto10.machiavillager.domain.perception.QueryRules;
import io.github.luneto10.machiavillager.domain.perception.ReadBudget;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * The nearest block of one ore kind near him. Chunks are visited nearest-first and the scan stops once nothing left
 * can be closer; sections without that ore are skipped; a hard block budget caps one query. Only loaded chunks are
 * read. Server thread only.
 */
final class OreSource implements FactSource {
    // Longer than this is worth a log line; shorter scans stay quiet.
    private static final long SLOW_MILLIS = 5;
    private static final int SECTION_SIZE = 16;
    // Every section read costs its whole block count against the budget.
    private static final int SECTION_BLOCKS = SECTION_SIZE * SECTION_SIZE * SECTION_SIZE;
    private static final int CHUNK_SHIFT = 4;

    @Override
    public QueryKind kind() {
        return QueryKind.ORE;
    }

    @Override
    public List<String> answer(Scene scene, QueryItem item) {
        Optional<OreKind> kind = OreKind.parse(item.arg());
        if (kind.isEmpty()) {
            return List.of(Facts.unknown(item.arg(), "an ore"));
        }
        BlockPos origin = scene.origin();
        return List.of(nearest(scene.level(), origin, kind.get())
                .map(pos -> Facts.oreFound(
                        kind.get(), pos.getX(), pos.getY(), pos.getZ(), origin.getX(), origin.getZ()))
                .orElseGet(() -> Facts.noOre(kind.get())));
    }

    private static Optional<BlockPos> nearest(ServerLevel level, BlockPos origin, OreKind kind) {
        long start = System.nanoTime();
        TagKey<Block> tag = tagOf(kind);
        ReadBudget budget = new ReadBudget(QueryRules.ORE_BLOCK_BUDGET);
        Hit best = null;
        for (OreSearch.ChunkVisit visit : OreSearch.chunksNearestFirst(
                origin.getX(), origin.getZ(), QueryRules.ORE_REACH_BLOCKS)) {
            if (best != null && OreSearch.canStop(best.distanceSquared(), visit.minDistanceSquared())) {
                break;
            }
            if (!budget.canRead(SECTION_BLOCKS)) {
                break;
            }
            LevelChunk chunk = level.getChunkSource().getChunkNow(visit.chunkX(), visit.chunkZ());
            if (chunk != null) {
                best = Hit.closer(best, scanChunk(chunk, origin, tag, budget));
            }
        }
        logIfSlow(System.nanoTime() - start);
        return Optional.ofNullable(best).map(hit -> hit.pos);
    }

    // The vanilla ore tags (data/minecraft/tags/block/<ore>_ores.json), so deepslate and nether variants count too.
    // 26.3 has constants for only gold, iron and copper, so every kind is named here by its tag id.
    private static TagKey<Block> tagOf(OreKind kind) {
        return TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace(Wire.name(kind) + "_ores"));
    }

    private static Hit scanChunk(LevelChunk chunk, BlockPos origin, TagKey<Block> tag, ReadBudget budget) {
        int reachY = QueryRules.ORE_REACH_Y_BLOCKS;
        int minSection = Math.max(chunk.getMinSectionY(), (origin.getY() - reachY) >> CHUNK_SHIFT);
        int maxSection = Math.min(chunk.getMaxSectionY(), (origin.getY() + reachY) >> CHUNK_SHIFT);
        Hit best = null;
        for (int sectionY : OreSearch.sectionsNearestFirst(origin.getY(), minSection, maxSection)) {
            LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(sectionY));
            // The section keeps a summary of its blocks: when it has no such ore, its blocks are never read.
            if (!section.maybeHas(state -> state.is(tag))) {
                continue;
            }
            if (!budget.tryCharge(SECTION_BLOCKS)) {
                break;
            }
            best = Hit.closer(best, scanSection(chunk, section, sectionY, origin, tag));
        }
        return best;
    }

    private static Hit scanSection(
            LevelChunk chunk, LevelChunkSection section, int sectionY, BlockPos origin, TagKey<Block> tag) {
        int baseX = chunk.getPos().getMinBlockX();
        int baseY = SectionPos.sectionToBlockCoord(sectionY);
        int baseZ = chunk.getPos().getMinBlockZ();
        Hit best = null;
        for (int localY = 0; localY < SECTION_SIZE; localY++) {
            for (int localZ = 0; localZ < SECTION_SIZE; localZ++) {
                for (int localX = 0; localX < SECTION_SIZE; localX++) {
                    // Coordinates are checked as numbers first: a BlockPos is only made for an ore that is in reach.
                    int x = baseX + localX;
                    int y = baseY + localY;
                    int z = baseZ + localZ;
                    if (withinReach(x, y, z, origin) && section.getBlockState(localX, localY, localZ).is(tag)) {
                        Hit ore = new Hit(new BlockPos(x, y, z), squaredDistance(x, y, z, origin));
                        best = Hit.closer(best, ore);
                    }
                }
            }
        }
        return best;
    }

    private static boolean withinReach(int x, int y, int z, BlockPos origin) {
        int reach = QueryRules.ORE_REACH_BLOCKS;
        boolean horizontal = Math.abs(x - origin.getX()) <= reach && Math.abs(z - origin.getZ()) <= reach;
        return horizontal && Math.abs(y - origin.getY()) <= QueryRules.ORE_REACH_Y_BLOCKS;
    }

    private static long squaredDistance(int x, int y, int z, BlockPos origin) {
        long dx = x - origin.getX();
        long dy = y - origin.getY();
        long dz = z - origin.getZ();
        return dx * dx + dy * dy + dz * dz;
    }

    private static void logIfSlow(long nanos) {
        long millis = TimeUnit.NANOSECONDS.toMillis(nanos);
        if (millis > SLOW_MILLIS) {
            Machiavillager.LOGGER.info("Ore scan took {} ms", millis);
        }
    }

    // A candidate ore block and its squared distance; the closest one wins.
    private record Hit(BlockPos pos, long distanceSquared) {

        static Hit closer(Hit current, Hit candidate) {
            if (candidate == null) {
                return current;
            }
            return current == null || candidate.distanceSquared() < current.distanceSquared() ? candidate : current;
        }
    }
}
