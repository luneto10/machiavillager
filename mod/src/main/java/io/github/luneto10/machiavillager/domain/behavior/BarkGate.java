package io.github.luneto10.machiavillager.domain.behavior;

import io.github.luneto10.machiavillager.domain.lines.LineKind;
import java.util.Objects;
import java.util.Optional;

/**
 * Holds unprompted speech for a while after he is hurt or in combat. One deferred line waits in a single slot:
 * a higher-ranked kind replaces it, and a repeat of the same kind only counts up. Pure Java: no Minecraft imports.
 */
public final class BarkGate<T> {
    /** How long unprompted speech is held after damage or combat: 10 seconds. */
    public static final long QUIET_TICKS = 200;

    /** A deferred line held longer than this is dropped instead of spoken: 60 seconds. */
    public static final long MAX_AGE_TICKS = 1_200;

    /** What happened to a line offered to the gate. */
    public enum Outcome {
        /** Not in a quiet window: speak now. */
        SPEAK_NOW,
        /** Took the empty slot. */
        HELD,
        /** Ranked above the waiting line: it took the slot and the old line was dropped. */
        REPLACED,
        /** Same kind as the waiting line: only its suppressed count went up. */
        MERGED,
        /** Ranked at or below the waiting line: dropped. */
        DROPPED
    }

    /** The waiting line: its kind, the speech to run, the tick it was held, and how many repeats were merged in. */
    public record Deferred<T>(LineKind kind, T speech, long heldAtTick, int suppressed) {}

    private long quietUntilTick;
    private Deferred<T> slot;

    /** Starts or extends the quiet window to {@code QUIET_TICKS} after this tick. It never shortens the window. */
    public void markQuiet(long nowTick) {
        quietUntilTick = Math.max(quietUntilTick, nowTick + QUIET_TICKS);
    }

    /** True while the quiet window is still open at this tick. */
    public boolean inQuietWindow(long nowTick) {
        return nowTick < quietUntilTick;
    }

    /** Offers one unprompted line. Outside the window it is spoken at once; inside it, the slot decides. */
    public Outcome offer(LineKind kind, long nowTick, T speech) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(speech, "speech");
        int rank = rank(kind);
        if (!inQuietWindow(nowTick)) {
            return Outcome.SPEAK_NOW;
        }
        if (slot == null) {
            slot = new Deferred<>(kind, speech, nowTick, 0);
            return Outcome.HELD;
        }
        if (slot.kind() == kind) {
            slot = new Deferred<>(kind, slot.speech(), slot.heldAtTick(), slot.suppressed() + 1);
            return Outcome.MERGED;
        }
        if (rank > rank(slot.kind())) {
            slot = new Deferred<>(kind, speech, nowTick, 0);
            return Outcome.REPLACED;
        }
        return Outcome.DROPPED;
    }

    /**
     * Takes the waiting line once the window has ended. Empty while the window is open, when nothing waits, or when
     * the line is older than {@code MAX_AGE_TICKS}; an old line is dropped as well.
     */
    public Optional<Deferred<T>> release(long nowTick) {
        if (slot == null || inQuietWindow(nowTick)) {
            return Optional.empty();
        }
        Deferred<T> held = slot;
        slot = null;
        if (nowTick - held.heldAtTick() > MAX_AGE_TICKS) {
            return Optional.empty();
        }
        return Optional.of(held);
    }

    /** How many repeats were merged into the waiting line; zero when nothing waits. */
    public int suppressed() {
        return slot == null ? 0 : slot.suppressed();
    }

    /** Forgets the waiting line and ends the window. */
    public void clear() {
        slot = null;
        quietUntilTick = 0;
    }

    private static int rank(LineKind kind) {
        return switch (kind) {
            case MUTTER -> 0;
            case BARK -> 1;
            case HINT -> 2;
            default -> throw new IllegalArgumentException("Not an unprompted line kind: " + kind);
        };
    }
}
