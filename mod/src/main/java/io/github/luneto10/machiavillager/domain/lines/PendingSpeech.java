package io.github.luneto10.machiavillager.domain.lines;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Speech waiting for a batch: one value per {@link LineKey}, each with the tick it stops being worth saying.
 * Pure Java: callers pass the tick, and a value is claimed once.
 */
public final class PendingSpeech<T> {
    // One waiter per key: the newest wait replaces the older one.
    private final Map<LineKey, Waiting<T>> waiting = new HashMap<>();

    /** Keeps {@code value} for this key until {@code expiresAtTick}. A second wait for the same key replaces the first. */
    public void park(LineKey key, T value, long expiresAtTick) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        waiting.put(key, new Waiting<>(value, expiresAtTick));
    }

    /** Removes the waiter for this key and returns its value. Empty when none waits or it has expired. */
    public Optional<T> claim(LineKey key, long nowTick) {
        // Removed even when expired, so a stale waiter never comes back later.
        Waiting<T> found = waiting.remove(Objects.requireNonNull(key, "key"));
        if (found == null || nowTick >= found.expiresAtTick()) {
            return Optional.empty();
        }
        return Optional.of(found.value());
    }

    /** Forgets every waiter. */
    public void clear() {
        waiting.clear();
    }

    // The waiting value and the tick from which it is too late to speak.
    private record Waiting<V>(V value, long expiresAtTick) {}
}
