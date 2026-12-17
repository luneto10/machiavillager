package io.github.luneto10.machiavillager.domain.lines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SavedLinePoolsTest {
    private static final LineKey BARK = new LineKey(LineKind.BARK, Phase.SEEDS, Mood.CALM, AffinityBand.NEUTRAL, LineSituation.NONE);

    @Test
    void validPool_loadsAsSaved() {
        Map<LineKey, List<String>> pools = SavedLinePools.parse(Map.of(BARK.id(), List.of("Hi, {player}.")));

        assertEquals(List.of("Hi, {player}."), pools.get(BARK));
    }

    @Test
    void invalidLines_areDroppedAndEmptyPoolsSkipped() {
        // A bark with {x} is a foreign placeholder, and an over-long line is refused by length.
        String tooLong = "a".repeat(LineRules.MAX_LENGTH + 1);
        Map<LineKey, List<String>> pools = SavedLinePools.parse(Map.of(
                BARK.id(), List.of("Hi {x}.", tooLong, "Fine line."),
                "bark:seeds:irritated:neutral", List.of("{x}")));

        assertEquals(List.of("Fine line."), pools.get(BARK));
        assertEquals(1, pools.size());
        assertFalse(pools.containsKey(
                new LineKey(LineKind.BARK, Phase.SEEDS, Mood.IRRITATED, AffinityBand.NEUTRAL, LineSituation.NONE)));
    }

    @Test
    void oldThreePartBarkAndHint_areDroppedOnLoad() {
        // Saved before bark and hint had bands: these keys can never be asked for again.
        Map<LineKey, List<String>> pools = SavedLinePools.parse(Map.of(
                "bark:seeds:calm", List.of("Hi, {player}."),
                "hint:seeds:bored", List.of("Village at {x}, {z}, {player}.")));

        assertEquals(Map.of(), pools);
    }

    @Test
    void bandedBark_andThreePartMutter_areKept() {
        Map<LineKey, List<String>> pools = SavedLinePools.parse(Map.of(
                "bark:seeds:calm:neutral", List.of("Hi, {player}."),
                "mutter:seeds:calm", List.of("Good stone under this hill.")));

        assertEquals(List.of("Hi, {player}."), pools.get(BARK));
        assertEquals(List.of("Good stone under this hill."),
                pools.get(new LineKey(LineKind.MUTTER, Phase.SEEDS, Mood.CALM, AffinityBand.NONE, LineSituation.NONE)));
    }

    @Test
    void mutterWithABand_isDroppedOnLoad() {
        Map<LineKey, List<String>> pools = SavedLinePools.parse(Map.of(
                "mutter:seeds:calm:neutral", List.of("Good stone under this hill.")));

        assertEquals(Map.of(), pools);
    }

    @Test
    void situationPool_isDroppedForAKindThatDoesNotUseOne() {
        Map<LineKey, List<String>> pools = SavedLinePools.parse(Map.of(
                "hurt:seeds:calm:rain", List.of("Ow, the rain.")));

        assertEquals(Map.of(), pools);
    }

    @Test
    void mutterSituationPool_isKept() {
        Map<LineKey, List<String>> pools = SavedLinePools.parse(Map.of(
                "mutter:seeds:calm:rain", List.of("Wet boots again.")));

        assertEquals(List.of("Wet boots again."),
                pools.get(new LineKey(LineKind.MUTTER, Phase.SEEDS, Mood.CALM, AffinityBand.NONE, LineSituation.RAIN)));
    }

    @Test
    void unknownIds_areSkipped() {
        Map<LineKey, List<String>> pools = SavedLinePools.parse(Map.of("gossip:seeds:calm", List.of("Hi.")));

        assertEquals(Map.of(), pools);
    }
}
