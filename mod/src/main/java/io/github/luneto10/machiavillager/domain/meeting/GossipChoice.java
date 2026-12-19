package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.lines.AffinityBand;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Picks the one player he talks badly about in a meeting: the player he likes least, among the bands he despises or
 * distrusts, and only when he has a real deed to talk about. Skips the summoned player and anyone who opted out of
 * insults. Pure: the names come in as a map.
 */
public final class GossipChoice {
    private GossipChoice() {}

    /**
     * The player to gossip about, or empty when nobody fits. {@code names} holds only the players that can be named
     * right now. The lowest affinity wins, and a tie goes to the lower name, so the choice is stable. The player
     * gossiped about last ({@code previous}) is passed over while anyone else fits.
     */
    public static Optional<UUID> pick(
            Map<UUID, Integer> affinities,
            Predicate<UUID> insultsOptedOut,
            Predicate<UUID> hasDeeds,
            UUID target,
            UUID previous,
            Map<UUID, String> names) {
        Predicate<UUID> fits = player -> !insultsOptedOut.test(player) && hasDeeds.test(player);
        Optional<UUID> fresh = lowest(affinities, fits, target, previous, names);
        return fresh.isPresent() ? fresh : lowest(affinities, fits, target, null, names);
    }

    private static Optional<UUID> lowest(
            Map<UUID, Integer> affinities,
            Predicate<UUID> fits,
            UUID target,
            UUID excluded,
            Map<UUID, String> names) {
        return affinities.entrySet().stream()
                .filter(entry -> !entry.getKey().equals(target))
                .filter(entry -> !entry.getKey().equals(excluded))
                .filter(entry -> isLow(entry.getValue()))
                .filter(entry -> fits.test(entry.getKey()))
                .filter(entry -> names.containsKey(entry.getKey()))
                .min(Comparator.comparingInt((Map.Entry<UUID, Integer> entry) -> entry.getValue())
                        .thenComparing(entry -> names.get(entry.getKey())))
                .map(Map.Entry::getKey);
    }

    private static boolean isLow(int affinity) {
        AffinityBand band = AffinityBand.of(affinity);
        return band == AffinityBand.DESPISED || band == AffinityBand.DISTRUSTED;
    }
}
