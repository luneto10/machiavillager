package io.github.luneto10.machiavillager.minecraft.meeting;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * The one player whose next chat line answers a meeting's closing question. The meeting opens and closes it on the
 * server thread; the chat handler may read it on another thread, so a single atomic reference holds the whole
 * snapshot and the claim is a compare-and-set: only the first line wins.
 */
public final class MeetingAnswers {

    // Who is being waited on, which meeting asked, and where the answer goes. Immutable, swapped as a whole.
    private record Waiting(UUID player, String meetingId, Consumer<String> onAnswer) {}

    private static final AtomicReference<Waiting> WAITING = new AtomicReference<>();

    private MeetingAnswers() {}

    /** Starts waiting for this player's next chat line, for this meeting. Replaces any earlier window. */
    public static void open(UUID player, String meetingId, Consumer<String> onAnswer) {
        WAITING.set(new Waiting(
                Objects.requireNonNull(player, "player"),
                Objects.requireNonNull(meetingId, "meetingId"),
                Objects.requireNonNull(onAnswer, "onAnswer")));
    }

    /** Stops waiting: later chat goes the normal way. */
    public static void close() {
        WAITING.set(null);
    }

    /**
     * Takes the window for this sender's line. Returns the handler for the answer when the sender is the one waited
     * on and nobody has taken the window yet; empty otherwise. Safe to call from any thread.
     */
    public static Optional<Consumer<String>> claim(UUID sender) {
        Waiting waiting = WAITING.get();
        if (waiting == null || !waiting.player().equals(sender)) {
            return Optional.empty();
        }
        // Compare-and-set: if another line already took it, this one goes the normal way.
        return WAITING.compareAndSet(waiting, null)
                ? Optional.of(waiting.onAnswer())
                : Optional.empty();
    }
}
