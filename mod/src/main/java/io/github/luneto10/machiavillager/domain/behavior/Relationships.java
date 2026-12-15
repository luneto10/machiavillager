package io.github.luneto10.machiavillager.domain.behavior;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * How much the NPC cares about each player and how independent he is. Values are clamped to [0, 100].
 * Immutable: every change returns a new object. Affinity becomes real in Checkpoint 7 (memory), independence
 * in #32 (ambition).
 */
public final class Relationships {
    public static final int MIN = 0;
    public static final int MAX = 100;
    /** A stranger starts neutral. */
    public static final int DEFAULT_AFFINITY = 50;
    /** Below this affinity he is cold to the player: no unprompted barks or hints go to them. */
    public static final int MIN_AFFINITY_FOR_FRIENDLY_LINES = 40;
    private static final int NO_INDEPENDENCE = 0;

    private final Map<UUID, Integer> affinities;
    private final Map<UUID, Commitment> commitments;
    private final int independence;

    private Relationships(Map<UUID, Integer> affinities, Map<UUID, Commitment> commitments, int independence) {
        this.affinities = Map.copyOf(affinities);
        this.commitments = Map.copyOf(commitments);
        this.independence = independence;
    }

    /** No players known yet, independence 0. */
    public static Relationships initial() {
        return new Relationships(Map.of(), Map.of(), NO_INDEPENDENCE);
    }

    /** The stance and opposing streak toward the player; undecided with no streak when unknown. */
    public Commitment commitmentOf(UUID player) {
        return commitments.getOrDefault(Objects.requireNonNull(player, "player"), Commitment.initial());
    }

    /** The stance saved for the player, or empty when no answer was ever saved for them. */
    public Optional<Stance> storedStance(UUID player) {
        return Optional.ofNullable(commitments.get(Objects.requireNonNull(player, "player")))
                .map(Commitment::stance);
    }

    /** All known commitments, immutable. */
    public Map<UUID, Commitment> commitments() {
        return commitments;
    }

    /** Returns a new object with the player's commitment set. */
    public Relationships withCommitment(UUID player, Commitment commitment) {
        Map<UUID, Commitment> updated = new HashMap<>(commitments);
        updated.put(Objects.requireNonNull(player, "player"), Objects.requireNonNull(commitment, "commitment"));
        return new Relationships(affinities, updated, independence);
    }

    /** Affinity toward the player, or {@link #DEFAULT_AFFINITY} when unknown. */
    public int affinityOf(UUID player) {
        return affinities.getOrDefault(Objects.requireNonNull(player, "player"), DEFAULT_AFFINITY);
    }

    /** All known affinities, immutable. */
    public Map<UUID, Integer> affinities() {
        return affinities;
    }

    public int independence() {
        return independence;
    }

    /** Rebuilds a saved state with no commitments yet. Values are clamped to [0, 100], like the other methods. */
    public static Relationships restored(Map<UUID, Integer> affinities, int independence) {
        return restored(affinities, Map.of(), independence);
    }

    /** Rebuilds a saved state. Values are clamped to [0, 100], like the other methods. */
    public static Relationships restored(
            Map<UUID, Integer> affinities, Map<UUID, Commitment> commitments, int independence) {
        Map<UUID, Integer> clamped = new HashMap<>();
        affinities.forEach((player, value) ->
                clamped.put(Objects.requireNonNull(player, "player"), clamp(value)));
        return new Relationships(clamped, commitments, clamp(independence));
    }

    /** Returns a new object with the player's affinity set, clamped to [0, 100]. */
    public Relationships withAffinity(UUID player, int value) {
        Map<UUID, Integer> updated = new HashMap<>(affinities);
        updated.put(Objects.requireNonNull(player, "player"), clamp(value));
        return new Relationships(updated, commitments, independence);
    }

    /** Returns a new object with independence set, clamped to [0, 100]. */
    public Relationships withIndependence(int value) {
        return new Relationships(affinities, commitments, clamp(value));
    }

    /** Companion behavior toward this player is allowed only while affinity > independence. */
    public boolean caresAbout(UUID player) {
        return affinityOf(player) > independence;
    }

    private static int clamp(int value) {
        return Math.clamp(value, MIN, MAX);
    }
}
