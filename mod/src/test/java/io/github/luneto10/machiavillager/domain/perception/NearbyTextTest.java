package io.github.luneto10.machiavillager.domain.perception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.perception.NearbyText.Kind;
import io.github.luneto10.machiavillager.domain.perception.NearbyText.Sighting;
import java.util.List;
import org.junit.jupiter.api.Test;

class NearbyTextTest {

    @Test
    void describe_saysNobodyNearbyWhenNothingIsInRange() {
        assertEquals(List.of("nobody nearby"), NearbyText.describe(List.of()));
    }

    @Test
    void describe_listsEachPlayerWithDistanceAndHealth() {
        List<String> facts = NearbyText.describe(List.of(
                new Sighting(Kind.PLAYER, "Ana", 14, 9),
                new Sighting(Kind.PLAYER, "luneto10", 20, 4)));

        assertEquals(List.of("player luneto10 (4 blocks, health 20), player Ana (9 blocks, health 14)"), facts);
    }

    @Test
    void describe_groupsHostileMobsByTypeWithCountAndNearest() {
        List<String> facts = NearbyText.describe(List.of(
                new Sighting(Kind.HOSTILE, "zombie", 20, 6),
                new Sighting(Kind.HOSTILE, "zombie", 20, 9),
                new Sighting(Kind.HOSTILE, "creeper", 20, 11)));

        assertEquals(List.of("hostile: 2 zombie (nearest 6 blocks), 1 creeper (nearest 11 blocks)"), facts);
    }

    @Test
    void describe_putsOtherMobsOnTheirOwnLine() {
        List<String> facts = NearbyText.describe(List.of(
                new Sighting(Kind.OTHER, "cow", 10, 5),
                new Sighting(Kind.PLAYER, "luneto10", 20, 4)));

        assertEquals(2, facts.size());
        assertEquals("others: 1 cow (nearest 5 blocks)", facts.get(1));
    }

    @Test
    void describe_neverMoreThanFiveGroupsOnALine() {
        List<Sighting> mobs = List.of(
                new Sighting(Kind.HOSTILE, "zombie", 20, 1),
                new Sighting(Kind.HOSTILE, "creeper", 20, 2),
                new Sighting(Kind.HOSTILE, "skeleton", 20, 3),
                new Sighting(Kind.HOSTILE, "spider", 20, 4),
                new Sighting(Kind.HOSTILE, "witch", 20, 5),
                new Sighting(Kind.HOSTILE, "slime", 20, 6));

        String line = NearbyText.describe(mobs).get(0);

        assertEquals(5, line.split(", ").length);
        assertTrue(!line.contains("slime"));
    }

    @Test
    void describe_keepsEveryFactWithinTheLengthLimit() {
        String longName = "p".repeat(60);
        List<Sighting> players = List.of(
                new Sighting(Kind.PLAYER, longName + "1", 20, 1),
                new Sighting(Kind.PLAYER, longName + "2", 20, 2),
                new Sighting(Kind.PLAYER, longName + "3", 20, 3));

        for (String fact : NearbyText.describe(players)) {
            assertTrue(fact.length() <= QueryRules.FACT_MAX_LENGTH);
        }
    }
}
