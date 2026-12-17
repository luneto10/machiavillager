package io.github.luneto10.machiavillager.domain.perception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FactsTest {

    @Test
    void fit_keepsAFactThatAlreadyFits() {
        assertEquals("no village within 256 blocks", Facts.fit("no village within 256 blocks"));
    }

    @Test
    void fit_cutsALongFactToTheLimitWithAnEllipsis() {
        String fact = Facts.fit("x".repeat(400));

        assertEquals(QueryRules.FACT_MAX_LENGTH, fact.length());
        assertEquals("...", fact.substring(fact.length() - 3));
    }

    @Test
    void fit_keepsAFactExactlyAtTheLimit() {
        String exact = "y".repeat(QueryRules.FACT_MAX_LENGTH);

        assertEquals(exact, Facts.fit(exact));
    }

    @Test
    void nearest_namesTheKindAndTheCompassPlace() {
        String fact = Facts.nearest("village", new LocateCache.Spot(-1569, -334), 0, 0);

        assertEquals("nearest village at x=-1569 z=-334, about 1604 blocks W", fact);
    }

    @Test
    void known_saysHeRemembersThePlace() {
        String fact = Facts.known("village", new LocateCache.Spot(-1569, -334), 0, 0);

        assertEquals("a village he knows of at x=-1569 z=-334, about 1604 blocks W", fact);
    }

    @Test
    void noneWithin_saysTheSearchRadius() {
        assertEquals("no village within 256 blocks", Facts.noneWithin("village"));
    }

    @Test
    void oreFound_givesTheBlockAndTheWay() {
        assertEquals("nearest diamond ore at 120 12 -34, about 6 blocks S",
                Facts.oreFound(OreKind.DIAMOND, 120, 12, -34, 118, -40));
    }

    @Test
    void noOre_namesTheOreAndTheReach() {
        assertEquals("no diamond ore within 48 blocks, at any depth", Facts.noOre(OreKind.DIAMOND));
    }

    @Test
    void notChecked_asksAgainLater() {
        assertEquals("village: not checked yet, ask again in a moment", Facts.notChecked("village"));
    }

    @Test
    void notHere_saysTheDimensionIsWrong() {
        assertEquals("village is not in this dimension", Facts.notHere("village"));
    }

    @Test
    void unknown_saysTheNameIsOffTheList() {
        assertEquals("fortress is not a structure I can check", Facts.unknown("fortress", "a structure"));
    }

    @Test
    void noArg_saysTheItemNeedsAName() {
        assertEquals("ore: needs a name", Facts.noArg(QueryKind.ORE));
    }

    @Test
    void notAnItem_saysSo() {
        assertEquals("sword_of_nothing is not an item", Facts.notAnItem("sword_of_nothing"));
    }

    @Test
    void couldNotCheck_namesOnlyTheKind() {
        assertEquals("nearby: could not check", Facts.couldNotCheck(QueryKind.NEARBY));
    }
}
