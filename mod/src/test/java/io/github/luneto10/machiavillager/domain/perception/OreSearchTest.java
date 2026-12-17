package io.github.luneto10.machiavillager.domain.perception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class OreSearchTest {

    @Test
    void chunksNearestFirst_visitsEveryChunkInReachOnce() {
        List<OreSearch.ChunkVisit> visits = OreSearch.chunksNearestFirst(0, 0, 48);

        assertEquals(49, visits.size());
    }

    @Test
    void chunksNearestFirst_putsTheChunkHoldingTheOriginFirst() {
        OreSearch.ChunkVisit first = OreSearch.chunksNearestFirst(8, 8, 48).get(0);

        assertEquals(0, first.chunkX());
        assertEquals(0, first.chunkZ());
        assertEquals(0L, first.minDistanceSquared());
    }

    @Test
    void chunksNearestFirst_keepsNegativeOriginsInTheirOwnChunk() {
        OreSearch.ChunkVisit first = OreSearch.chunksNearestFirst(-1, -1, 16).get(0);

        assertEquals(-1, first.chunkX());
        assertEquals(-1, first.chunkZ());
    }

    @Test
    void chunksNearestFirst_isSortedByDistanceFromTheOrigin() {
        List<OreSearch.ChunkVisit> visits = OreSearch.chunksNearestFirst(5, -20, 48);

        for (int i = 1; i < visits.size(); i++) {
            assertTrue(visits.get(i - 1).minDistanceSquared() <= visits.get(i).minDistanceSquared());
        }
    }

    @Test
    void canStop_whenTheBestIsNearerThanTheNextChunkCanBe() {
        assertTrue(OreSearch.canStop(10, 16));
    }

    @Test
    void canStop_isFalseOnATieBecauseAnEqualBlockIsNoCloser() {
        assertFalse(OreSearch.canStop(16, 16));
    }

    @Test
    void sectionsNearestFirst_startsWithTheSectionNearestTheOriginHeight() {
        // Origin y 60 is in section 3 (centre 56, four blocks away) before section 4 (centre 72, twelve away).
        List<Integer> sections = OreSearch.sectionsNearestFirst(60, -4, 19);

        assertEquals(3, sections.get(0));
        assertEquals(24, sections.size());
    }
}
