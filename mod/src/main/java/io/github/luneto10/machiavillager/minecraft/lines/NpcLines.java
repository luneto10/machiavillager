package io.github.luneto10.machiavillager.minecraft.lines;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.bridge.EventIds;
import io.github.luneto10.machiavillager.domain.bridge.LinesNeededEvent;
import io.github.luneto10.machiavillager.domain.lines.AffinityBand;
import io.github.luneto10.machiavillager.domain.lines.LineBank;
import io.github.luneto10.machiavillager.domain.lines.LineKey;
import io.github.luneto10.machiavillager.domain.lines.LineKind;
import io.github.luneto10.machiavillager.domain.lines.LineRules;
import io.github.luneto10.machiavillager.domain.lines.LineSituation;
import io.github.luneto10.machiavillager.domain.lines.LineSource;
import io.github.luneto10.machiavillager.domain.lines.PendingSpeech;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.time.Cooldown;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.server.MinecraftServer;

/**
 * The spoken lines of one server run: takes a line for the moment, and asks the backend for a new batch when a
 * pool runs low. Every method runs on the server thread and does no I/O: sends go through the bridge's queue.
 */
public final class NpcLines {
    private final MinecraftServer server;
    private final BooleanSupplier backendUp;
    // Sends a lines_needed event; returns false when it was not sent (no connection).
    private final Predicate<LinesNeededEvent> sender;
    private final LineSource source;
    private final PendingSpeech<Consumer<String>> pending = new PendingSpeech<>();
    // Ticks a waiting hurt line stays worth saying: 15 seconds.
    private static final long PENDING_SPEECH_TICKS = 300;
    // Ticks between two unprompted lines: 60 seconds.
    private static final long UNPROMPTED_GAP_TICKS = 1_200;
    private final Cooldown cap = new Cooldown(UNPROMPTED_GAP_TICKS);
    // Tick the link was first seen down in the current outage; NOT_DOWN while it is up.
    private static final long NOT_DOWN = -1L;
    private long downSinceTick = NOT_DOWN;

    /** Starts from the pools saved with the world, so a restart keeps the batches already delivered. */
    public NpcLines(MinecraftServer server, BooleanSupplier backendUp, Predicate<LinesNeededEvent> sender) {
        this.server = server;
        this.backendUp = backendUp;
        this.sender = sender;
        this.source = new LineSource(new LineBank(StoryData.get(server).linePools()));
    }

    /**
     * A line for the moment, or empty when he stays silent. The global cap is checked first, so a refused speech
     * never uses up a line. A cached or fallback line counts as an unprompted speech. A forced line (dev) skips the
     * cap and is not counted, so a dev test never delays the real dice. Kinds without a band pass AffinityBand.NONE,
     * and kinds without a situation pass LineSituation.NONE. A situation whose pool has no line yet speaks the plain
     * pool of the same moment for this speech, while the situation's own batch is still asked for.
     */
    public Optional<String> take(
            LineKind kind, Phase phase, Mood mood, AffinityBand band, LineSituation situation, boolean forced) {
        long now = server.getTickCount();
        // Sampled before the cap check, so the outage clock sees every moment he could have spoken.
        boolean up = backendUp.getAsBoolean();
        boolean fallbackAllowed = trackOutage(up, now);
        if (!forced && !cap.isReady(now)) {
            return Optional.empty();
        }

        LineKey key = new LineKey(kind, phase, mood, band, situation);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        LineSource.Next next = source.next(key, up, fallbackAllowed, now, random);
        if (next.askBackend()) {
            requestBatch(key);
        }

        Optional<String> template = next.template();
        if (template.isEmpty() && situation != LineSituation.NONE) {
            // The situation's pool is still filling: he says a plain line of this moment rather than stay silent.
            template = source.bank().pick(new LineKey(kind, phase, mood, band, LineSituation.NONE), random);
        }
        if (template.isEmpty()) {
            return Optional.empty();
        }

        // Counted only now, when the line is really handed out to be spoken; a forced line stays out of the cap.
        if (!forced) {
            cap.markUsed(now);
        }
        return template;
    }

    /**
     * A scripted line for a reaction or a meeting topic: the same pool and the same refill as {@link #take}, but it
     * skips the speech cap and is not counted, since he did not choose to talk. Empty when the pool is empty.
     */
    public Optional<String> takeScripted(LineKind kind, Phase phase, Mood mood, AffinityBand band) {
        return take(kind, phase, mood, band, LineSituation.NONE, true);
    }

    /**
     * Like {@link #takeScripted}, but when the pool is empty the line is not lost: {@code speak} is kept and called
     * with the first line of the batch that arrives for this key, within {@link #PENDING_SPEECH_TICKS}.
     */
    public void takeScriptedOrWait(
            LineKind kind, Phase phase, Mood mood, AffinityBand band, Consumer<String> speak) {
        Optional<String> line = takeScripted(kind, phase, mood, band);
        if (line.isPresent()) {
            speak.accept(line.get());
            return;
        }
        // The batch request was already sent by take(); the waiter is claimed when that batch is delivered.
        pending.park(
                new LineKey(kind, phase, mood, band, LineSituation.NONE),
                speak,
                server.getTickCount() + PENDING_SPEECH_TICKS);
    }

    /** Dev: empties every pool, in memory and in the saved story. Returns how many pools had lines. */
    public int clear() {
        pending.clear();
        int cleared = source.bank().clear();
        StoryData.get(server).setLinePools(source.bank().snapshot());
        return cleared;
    }

    /**
     * Stores a batch the backend sent for one key. Invalid lines are dropped; a batch with too few valid lines is
     * refused and nothing is stored. Returns whether the batch was stored.
     */
    public boolean deliver(
            LineKind kind, Phase phase, Mood mood, AffinityBand band, LineSituation situation, List<String> lines) {
        List<String> valid = LineRules.validLines(kind, situation, lines);
        if (valid.size() < LineRules.MIN_VALID_LINES) {
            return false;
        }

        LineKey key = new LineKey(kind, phase, mood, band, situation);
        source.bank().deliver(key, valid);
        // Saved with the world, so the pools survive a restart without asking again.
        StoryData.get(server).setLinePools(source.bank().snapshot());
        // A waiting hurt line gets one fresh line from the batch that just arrived; an expired waiter is dropped.
        pending.claim(key, server.getTickCount()).ifPresent(speak ->
                source.bank().pick(key, ThreadLocalRandom.current()).ifPresent(speak));
        Machiavillager.LOGGER.info("deliver_lines stored kind={} n={}", Wire.name(kind), valid.size());
        return true;
    }

    // Starts the outage clock on the first down sample and stops it on an up sample. True once the outage is long.
    private boolean trackOutage(boolean up, long nowTicks) {
        if (up) {
            downSinceTick = NOT_DOWN;
            return false;
        }

        // A short reconnect never reaches the threshold, so it stays silent instead of speaking the fallbacks.
        if (downSinceTick == NOT_DOWN) {
            downSinceTick = nowTicks;
        }
        return nowTicks - downSinceTick >= LineSource.FALLBACK_AFTER_TICKS;
    }

    // Sends the request for a batch. Logged by kind, phase and mood only; no line text is involved.
    private void requestBatch(LineKey key) {
        LinesNeededEvent event = new LinesNeededEvent(
                EventIds.newEventId(),
                Instant.now(),
                key.kind(),
                key.phase(),
                key.mood(),
                bandOnWire(key),
                situationOnWire(key));
        if (!sender.test(event)) {
            return;
        }
        Machiavillager.LOGGER.info("lines_needed sent kind={} phase={} mood={}",
                Wire.name(event.kind()), Wire.name(event.phase()), Wire.name(event.mood()));
    }

    // The band goes out only for the kinds that carry one; the backend refuses a band on the other kinds.
    private static String bandOnWire(LineKey key) {
        return key.kind().usesBand() ? key.band().wire().orElse(null) : null;
    }

    // The situation goes out only for the kind that uses one; the plain pool of every other kind sends none.
    private static String situationOnWire(LineKey key) {
        return key.kind().usesSituation() ? key.situation().wire().orElse(null) : null;
    }
}
