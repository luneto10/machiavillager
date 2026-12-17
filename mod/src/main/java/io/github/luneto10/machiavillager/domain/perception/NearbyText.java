package io.github.luneto10.machiavillager.domain.perception;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Words the living things around him as at most three facts: players one by one, hostile mobs and everything else
 * grouped by type. Pure Java: the sightings arrive as plain records.
 */
public final class NearbyText {
    private static final String NOBODY = "nobody nearby";

    private NearbyText() {}

    /** What a sighting is: players are named, hostile and other mobs are grouped by type. */
    public enum Kind { PLAYER, HOSTILE, OTHER }

    /**
     * One living thing near him.
     *
     * @param kind player, hostile or other
     * @param name the player's name, or the mob's type (such as zombie)
     * @param health whole health points
     * @param blocks whole blocks from him
     */
    public record Sighting(Kind kind, String name, int health, int blocks) {}

    /** The facts for these sightings, one per line kind that has anything in it. */
    public static List<String> describe(List<Sighting> sightings) {
        List<String> facts = new ArrayList<>();
        List<Sighting> players = ofKind(sightings, Kind.PLAYER);
        if (!players.isEmpty()) {
            facts.add(Facts.fit(playerLine(players)));
        }
        List<Sighting> hostile = ofKind(sightings, Kind.HOSTILE);
        if (!hostile.isEmpty()) {
            facts.add(Facts.fit("hostile: " + groupLine(hostile)));
        }
        List<Sighting> others = ofKind(sightings, Kind.OTHER);
        if (!others.isEmpty()) {
            facts.add(Facts.fit("others: " + groupLine(others)));
        }
        return facts.isEmpty() ? List.of(NOBODY) : facts;
    }

    private static String playerLine(List<Sighting> players) {
        return players.stream()
                .sorted(Comparator.comparingInt(Sighting::blocks))
                .limit(QueryRules.LINE_ITEMS_MAX)
                .map(s -> "player " + s.name() + " (" + s.blocks() + " blocks, health " + s.health() + ")")
                .collect(Collectors.joining(", "));
    }

    // Each type becomes "2 zombie (nearest 6 blocks)"; the groups closest to him come first.
    private static String groupLine(List<Sighting> sightings) {
        Map<String, List<Sighting>> byType = sightings.stream().collect(Collectors.groupingBy(Sighting::name));
        return byType.entrySet().stream()
                .sorted(Comparator.comparingInt(e -> nearest(e.getValue())))
                .limit(QueryRules.LINE_ITEMS_MAX)
                .map(e -> e.getValue().size() + " " + e.getKey() + " (nearest " + nearest(e.getValue()) + " blocks)")
                .collect(Collectors.joining(", "));
    }

    private static int nearest(List<Sighting> sightings) {
        return sightings.stream().mapToInt(Sighting::blocks).min().orElse(0);
    }

    private static List<Sighting> ofKind(List<Sighting> sightings, Kind kind) {
        return sightings.stream().filter(s -> s.kind() == kind).toList();
    }
}
