package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GossipChoiceTest {
    private static final UUID TARGET = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final UUID CARL = UUID.fromString("00000000-0000-0000-0000-000000000004");

    @Test
    void aDespisedPlayerIsChosen() {
        assertEquals(Optional.of("Ana"), pick(Map.of(ANA, 10), Set.of(), Map.of(ANA, "Ana")));
    }

    @Test
    void aDistrustedPlayerIsChosen() {
        assertEquals(Optional.of("Bob"), pick(Map.of(BOB, 35), Set.of(), Map.of(BOB, "Bob")));
    }

    @Test
    void aNeutralOrWarmPlayerIsNeverChosen() {
        Map<UUID, Integer> affinities = Map.of(CARL, 60);

        assertEquals(Optional.empty(), pick(affinities, Set.of(), Map.of(CARL, "Carl")));
    }

    @Test
    void theSummonedPlayerIsNeverChosen() {
        assertEquals(Optional.empty(), pick(Map.of(TARGET, 0), Set.of(), Map.of(TARGET, "Luciano")));
    }

    @Test
    void aPlayerHeHasNothingAgainstIsNotChosen() {
        Map<UUID, Integer> affinities = Map.of(ANA, 5, BOB, 30);
        Map<UUID, String> names = Map.of(ANA, "Ana", BOB, "Bob");

        assertEquals(
                Optional.of("Bob"),
                GossipChoice.pick(affinities, id -> false, BOB::equals, TARGET, null, names).map(names::get));
    }

    @Test
    void aPlayerWhoOptedOutOfInsultsIsNotChosen() {
        Map<UUID, Integer> affinities = Map.of(ANA, 5, BOB, 30);
        Map<UUID, String> names = Map.of(ANA, "Ana", BOB, "Bob");

        assertEquals(Optional.of("Bob"), pick(affinities, Set.of(ANA), names));
    }

    @Test
    void theLowestAffinityWins() {
        Map<UUID, Integer> affinities = Map.of(ANA, 30, BOB, 5);
        Map<UUID, String> names = Map.of(ANA, "Ana", BOB, "Bob");

        assertEquals(Optional.of("Bob"), pick(affinities, Set.of(), names));
    }

    @Test
    void aPlayerWhoIsNotOnlineCannotBeNamed() {
        assertEquals(Optional.empty(), pick(Map.of(ANA, 0), Set.of(), Map.of()));
    }

    @Test
    void noPlayersMeansNoGossip() {
        assertEquals(Optional.empty(), pick(Map.of(), Set.of(), Map.of()));
    }

    @Test
    void theLastPlayerGossipedAboutIsPassedOverWhileAnotherFits() {
        Map<UUID, Integer> affinities = Map.of(ANA, 5, BOB, 20);
        Map<UUID, String> names = Map.of(ANA, "Ana", BOB, "Bob");

        assertEquals(Optional.of("Bob"), pick(affinities, Set.of(), ANA, names));
    }

    @Test
    void theLastPlayerGossipedAboutIsChosenAgainWhenNobodyElseFits() {
        assertEquals(Optional.of("Ana"), pick(Map.of(ANA, 5), Set.of(), ANA, Map.of(ANA, "Ana")));
    }

    private static Optional<String> pick(Map<UUID, Integer> affinities, Set<UUID> optedOut, Map<UUID, String> names) {
        return pick(affinities, optedOut, null, names);
    }

    private static Optional<String> pick(
            Map<UUID, Integer> affinities, Set<UUID> optedOut, UUID previous, Map<UUID, String> names) {
        return GossipChoice.pick(affinities, optedOut::contains, id -> true, TARGET, previous, names).map(names::get);
    }
}
