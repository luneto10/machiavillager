package io.github.luneto10.machiavillager.domain.perception;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The order and stop rule of an ore search: chunks nearest-first, sections nearest-in-Y first. Done by distance so
 * the search can stop early once nothing left can be closer. Pure Java: no Minecraft imports.
 */
public final class OreSearch {
    private static final int CHUNK_SHIFT = 4;
    private static final int CHUNK_SIZE = 16;
    private static final int SECTION_SIZE = 16;

    /**
     * A chunk to read, with the least squared distance from the origin to any of its columns.
     *
     * @param chunkX chunk x
     * @param chunkZ chunk z
     * @param minDistanceSquared least squared horizontal distance from the origin to this chunk
     */
    public record ChunkVisit(int chunkX, int chunkZ, long minDistanceSquared) {}

    private OreSearch() {}

    /** Every chunk inside the horizontal reach, the closest to the origin first. */
    public static List<ChunkVisit> chunksNearestFirst(int originX, int originZ, int reachBlocks) {
        int minChunkX = (originX - reachBlocks) >> CHUNK_SHIFT;
        int maxChunkX = (originX + reachBlocks) >> CHUNK_SHIFT;
        int minChunkZ = (originZ - reachBlocks) >> CHUNK_SHIFT;
        int maxChunkZ = (originZ + reachBlocks) >> CHUNK_SHIFT;
        List<ChunkVisit> visits = new ArrayList<>();
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                long gapX = axisGap(chunkX, originX);
                long gapZ = axisGap(chunkZ, originZ);
                visits.add(new ChunkVisit(chunkX, chunkZ, gapX * gapX + gapZ * gapZ));
            }
        }
        visits.sort(Comparator.comparingLong(ChunkVisit::minDistanceSquared));
        return visits;
    }

    /**
     * True when no chunk at or after the next one can hold a closer block: the best found is nearer than the
     * nearest possible block of the next chunk. Chunks come nearest-first, so the rest can be skipped too.
     */
    public static boolean canStop(long bestDistanceSquared, long nextMinDistanceSquared) {
        return bestDistanceSquared < nextMinDistanceSquared;
    }

    /** The section indices of a chunk's Y range, ordered by how close their middle is to the origin's height. */
    public static List<Integer> sectionsNearestFirst(int originY, int minSectionY, int maxSectionY) {
        List<Integer> sections = new ArrayList<>();
        for (int sectionY = minSectionY; sectionY <= maxSectionY; sectionY++) {
            sections.add(sectionY);
        }
        sections.sort(Comparator.comparingLong(sectionY -> Math.abs(sectionCenter(sectionY) - originY)));
        return sections;
    }

    // How far the origin lies outside a chunk on one axis; zero when it is inside that chunk's span.
    private static long axisGap(int chunk, int origin) {
        long low = (long) chunk * CHUNK_SIZE;
        long high = low + CHUNK_SIZE - 1;
        if (origin < low) {
            return low - origin;
        }
        return origin > high ? origin - high : 0;
    }

    private static long sectionCenter(int sectionY) {
        return (long) sectionY * SECTION_SIZE + SECTION_SIZE / 2;
    }
}
