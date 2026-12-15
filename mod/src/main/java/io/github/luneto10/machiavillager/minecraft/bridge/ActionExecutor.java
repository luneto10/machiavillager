package io.github.luneto10.machiavillager.minecraft.bridge;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.bridge.BridgeClient;
import io.github.luneto10.machiavillager.domain.behavior.ComeAnswer;
import io.github.luneto10.machiavillager.domain.bridge.ActionStatus;
import io.github.luneto10.machiavillager.domain.bridge.ComeToAction;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.RelationshipNudges;
import io.github.luneto10.machiavillager.domain.bridge.DeliverLinesAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverMeetingAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverMeetingReplyAction;
import io.github.luneto10.machiavillager.domain.meeting.MeetingReplies;
import io.github.luneto10.machiavillager.domain.bridge.SpeakAction;
import io.github.luneto10.machiavillager.domain.bridge.SuggestRelationshipAction;
import io.github.luneto10.machiavillager.domain.lines.AffinityBand;
import io.github.luneto10.machiavillager.domain.meeting.MeetingScripts;
import io.github.luneto10.machiavillager.domain.lines.LineKind;
import io.github.luneto10.machiavillager.domain.speech.SpeechQueue;
import io.github.luneto10.machiavillager.domain.speech.SpeechRules;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.time.Cooldown;
import io.github.luneto10.machiavillager.domain.time.PerPlayerCooldown;
import io.github.luneto10.machiavillager.minecraft.lines.NpcLines;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerEntity;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Carries out bridge actions on the server thread. Only speak exists so far. Each request is checked in order,
 * answered through the bridge, then paced one tick at a time. Every method runs on the server thread.
 */
public final class ActionExecutor {
    static final String NPC_UNAVAILABLE = "npc_unavailable";
    static final String BUSY = "busy";
    static final String PLAYER_OFFLINE = "player_offline";
    static final String RATE_LIMITED = "rate_limited";
    static final String INVALID_LINES = "invalid_lines";
    static final String INVALID_MEETING = "invalid_meeting";
    static final String INVALID_MEETING_REPLY = "invalid_meeting_reply";
    static final String REFUSED = "refused";
    // Orders cannot be spammed: the same player can call him at most once every 30 seconds.
    static final long COME_COOLDOWN_TICKS = 600;

    private final MinecraftServer server;
    private final BridgeClient bridge;
    // Empty when the wait is zero, which means no limit.
    private final Optional<Cooldown> unpromptedCooldown;
    // Holds the model label of the last accepted reply, for the dev boss bar.
    private final ModelLine lastReply;
    // Applies suggested affinity changes; shared with the dev nudge command so both use the same limits.
    private final RelationshipNudger nudger;
    // The spoken lines: the pools the backend fills, and the fallbacks used while it is down.
    private final NpcLines lines;
    // The whole talks of summoned meetings, waiting for their meeting to speak them.
    private final MeetingScripts scripts;
    // The one reply a meeting may await; a reply is kept only while its meeting waits for it.
    private final MeetingReplies replies;
    // The speech in progress, or null while he is silent.
    private ActiveSpeech speech;
    // Started only when he really goes, so a refused call does not use up the player's next one. Read by the
    // player_chat snapshot too, so the AI never promises a come this executor would refuse.
    private final PerPlayerCooldown comeCooldown = new PerPlayerCooldown(COME_COOLDOWN_TICKS);

    /** Creates the executor for one server session. The wait is the minimum gap between unprompted speeches. */
    public ActionExecutor(
            MinecraftServer server,
            BridgeClient bridge,
            Duration unpromptedWait,
            ModelLine lastReply,
            RelationshipNudger nudger,
            NpcLines lines,
            MeetingScripts scripts,
            MeetingReplies replies) {
        this.server = Objects.requireNonNull(server, "server");
        this.bridge = Objects.requireNonNull(bridge, "bridge");
        this.lastReply = Objects.requireNonNull(lastReply, "lastReply");
        this.nudger = Objects.requireNonNull(nudger, "nudger");
        this.lines = Objects.requireNonNull(lines, "lines");
        this.scripts = Objects.requireNonNull(scripts, "scripts");
        this.replies = Objects.requireNonNull(replies, "replies");
        long ticks = SpeechRules.toTicks(Objects.requireNonNull(unpromptedWait, "unpromptedWait"));
        this.unpromptedCooldown = ticks > 0 ? Optional.of(new Cooldown(ticks)) : Optional.empty();
    }

    /**
     * A speak request from the backend. Checks run in order and stop at the first refusal: the NPC must be loaded,
     * he must not already be busy, a private recipient must be online, and the rate limit must allow it.
     */
    public void speak(SpeakAction action) {
        String id = action.requestId();
        Optional<MachiavillagerEntity> npc = MachiavillagerLookup.find(server);
        if (npc.isEmpty()) {
            reject(id, NPC_UNAVAILABLE);
            return;
        }
        // One speech or meeting at a time: a second request waits for the backend to try again.
        if (speech != null || npc.get().inMeeting()) {
            reject(id, BUSY);
            return;
        }
        // Checked before the rate limit, so a refused private speech does not use up the unprompted allowance.
        if (action.to().isPresent() && server.getPlayerList().getPlayer(action.to().get()) == null) {
            reject(id, PLAYER_OFFLINE);
            return;
        }
        // Last check on purpose: it starts the cooldown, so it must run only when the speech really goes ahead.
        if (!allowedByRateLimit(action)) {
            reject(id, RATE_LIMITED);
            return;
        }

        bridge.send(new ActionStatus.Accepted(id));
        bridge.send(new ActionStatus.Running(id));
        // Dev only: the boss bar shows the model of the last reply. A canned line has no model, so it says so.
        lastReply.record(action.model(), action.latencyMs());
        npc.get().setSpeaking(true);
        Optional<ServerPlayer> recipient = action.to().map(server.getPlayerList()::getPlayer);
        speech = new ActiveSpeech(id, npc.get(), new SpeechQueue(action.lines()), recipient);
    }

    /**
     * A suggested affinity change from the backend. It is instant: the limits decide, the change is written at once,
     * and the statuses say whether it was applied. Server thread only.
     */
    public void suggestRelationship(SuggestRelationshipAction action) {
        String id = action.requestId();
        RelationshipNudges.Result result = nudger.suggest(action.player(), action.affinityDelta(), action.reason());
        if (result instanceof RelationshipNudges.Rejected rejected) {
            reject(id, rejected.reason());
            return;
        }
        // Same statuses as a speech that ends at once: accepted, running, then succeeded.
        bridge.send(new ActionStatus.Accepted(id));
        bridge.send(new ActionStatus.Running(id));
        bridge.send(new ActionStatus.Succeeded(id));
    }

    /**
     * A batch of lines from the backend for one kind, phase, mood and band. It is stored, never spoken here.
     * Unknown spellings, a band that does not match the kind, or too few valid lines are refused as invalid_lines.
     * Server thread only.
     */
    public void deliverLines(DeliverLinesAction action) {
        String id = action.requestId();
        Optional<LineKind> kind = LineKind.fromWire(action.kind());
        Optional<Phase> phase = wireValue(Phase.class, action.phase());
        Optional<Mood> mood = wireValue(Mood.class, action.mood());
        Optional<AffinityBand> band = kind.flatMap(known -> bandFor(known, action.band()));
        // Short-circuit on purpose: the values are read only once all of them are known.
        if (kind.isEmpty() || phase.isEmpty() || mood.isEmpty() || band.isEmpty()
                || !lines.deliver(kind.get(), phase.get(), mood.get(), band.get(), action.lines())) {
            reject(id, INVALID_LINES);
            return;
        }

        // Same statuses as a speech that ends at once: accepted, running, then succeeded.
        bridge.send(new ActionStatus.Accepted(id));
        bridge.send(new ActionStatus.Running(id));
        bridge.send(new ActionStatus.Succeeded(id));
        // Logged by id and count only, never the line text.
        Machiavillager.LOGGER.info("deliver_lines id={} n={}", id, action.lines().size());
    }

    /**
     * The whole talk of one meeting from the backend. It is stored for the meeting to speak, never spoken here.
     * An unknown or answered meeting id, a line count that differs from the topics asked, or a bad line is refused
     * as invalid_meeting. Server thread only.
     */
    public void deliverMeeting(DeliverMeetingAction action) {
        String id = action.requestId();
        // The talk is stored only when every check passes; a refused one leaves the meeting on its fallback.
        if (!scripts.accept(action.meetingId(), action.lines())) {
            reject(id, INVALID_MEETING);
            return;
        }

        // Same statuses as deliver_lines: accepted, running, then succeeded.
        bridge.send(new ActionStatus.Accepted(id));
        bridge.send(new ActionStatus.Running(id));
        bridge.send(new ActionStatus.Succeeded(id));
        // Logged by id and count only, never the line text.
        Machiavillager.LOGGER.info("deliver_meeting id={} n={}", action.meetingId(), action.lines().size());
    }

    /**
     * The backend's line after the player's answer to the closing question. It is kept only while its meeting waits
     * for it; an unknown, late or repeated reply, or a bad line, is refused as invalid_meeting_reply. Server thread only.
     */
    public void deliverMeetingReply(DeliverMeetingReplyAction action) {
        String id = action.requestId();
        if (!replies.accept(action.meetingId(), action.answer(), action.line())) {
            reject(id, INVALID_MEETING_REPLY);
            return;
        }

        // Same statuses as deliver_meeting: accepted, running, then succeeded.
        bridge.send(new ActionStatus.Accepted(id));
        bridge.send(new ActionStatus.Running(id));
        bridge.send(new ActionStatus.Succeeded(id));
        // Logged by meeting id and answer only, never the line text.
        Machiavillager.LOGGER.info("deliver_meeting_reply id={} answer={}",
                action.meetingId(), action.answer().wireName());
    }

    /**
     * A player asked him to come. The backend sends it only when the snapshot said he comes, but his mood or the
     * player may have changed since, so the same rule is checked again here, then the per-player cooldown.
     */
    public void comeTo(ComeToAction action) {
        String id = action.requestId();
        Optional<MachiavillagerEntity> npc = MachiavillagerLookup.find(server);
        if (npc.isEmpty()) {
            reject(id, NPC_UNAVAILABLE);
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(action.player());
        if (player == null) {
            reject(id, PLAYER_OFFLINE);
            return;
        }
        // A meeting owns him until it ends.
        if (npc.get().inMeeting()) {
            reject(id, BUSY);
            return;
        }
        // The same rule the snapshot used, cooldown included.
        boolean cares = StoryData.get(server).relationships().caresAbout(player.getUUID());
        ComeAnswer answer = ComeAnswer.decide(
                npc.get().mood(), cares, player.level() == npc.get().level(), cameRecently(player.getUUID()));
        if (answer != ComeAnswer.COMES) {
            reject(id, answer == ComeAnswer.JUST_CAME ? RATE_LIMITED : REFUSED);
            return;
        }
        comeCooldown.markUsed(player.getUUID(), server.getTickCount());

        // Instant like a suggestion: he is set on his way, and the walk or teleport is the brain's job.
        npc.get().comeTo(player);
        bridge.send(new ActionStatus.Accepted(id));
        bridge.send(new ActionStatus.Running(id));
        bridge.send(new ActionStatus.Succeeded(id));
    }

    /** True while his come cooldown for this player runs: he went to them less than 30 seconds ago. */
    public boolean cameRecently(UUID player) {
        return !comeCooldown.isReady(player, server.getTickCount());
    }

    /** Called at the end of every server tick: says the next line when its turn comes, or ends the speech. */
    public void tick() {
        ActiveSpeech current = speech;
        if (current == null) {
            return;
        }
        // A removed NPC cannot finish his lines, so the request fails rather than hanging.
        if (current.npc().isRemoved()) {
            abort(current, NPC_UNAVAILABLE);
            return;
        }
        // Private lines have nobody to reach once the recipient is gone, so the request fails the same way.
        if (current.recipientLeft(server)) {
            abort(current, PLAYER_OFFLINE);
            return;
        }
        // Same order as the meeting: the closing line is read before the speech is called finished.
        if (current.queue().finished()) {
            finish(current);
            return;
        }
        current.queue().tick().ifPresent(line -> speakLine(current, line));
    }

    /**
     * A normal chat message from a player. Within hearing range it cuts normal speech after the current line.
     * Commands never reach here; BridgeLifecycle filters them out. Private speech is never cut short.
     */
    public void onPlayerChat(ServerPlayer sender) {
        ActiveSpeech current = speech;
        if (current == null || current.interrupted() || !current.interruptible() || !current.hears(sender)) {
            return;
        }
        current.interrupt();
    }

    // Private lines go only to the recipient; normal lines are heard by everyone nearby.
    private static void speakLine(ActiveSpeech current, String line) {
        current.recipient().ifPresentOrElse(
                player -> NpcSpeech.tellPrivately(current.npc(), player, line),
                () -> NpcSpeech.say(current.npc(), line));
    }

    // Reports how the speech ended and frees him for the brain again.
    private void finish(ActiveSpeech current) {
        speech = null;
        current.npc().setSpeaking(false);
        if (current.interrupted()) {
            bridge.send(new ActionStatus.Interrupted(
                    current.requestId(), current.queue().spoken(), current.queue().total()));
        } else {
            bridge.send(new ActionStatus.Succeeded(current.requestId()));
        }
    }

    // Ends a speech that cannot finish, and says why. Frees him for the brain again.
    private void abort(ActiveSpeech current, String reason) {
        speech = null;
        current.npc().setSpeaking(false);
        bridge.send(new ActionStatus.Failed(current.requestId(), reason));
    }

    // A reply answers a player who spoke to him, so it is not unprompted: it skips the limit and never uses it up.
    private boolean allowedByRateLimit(SpeakAction action) {
        return action.inReplyTo().isPresent() || takeRateLimit();
    }

    // Every other speak counts as unprompted, private ones included.
    private boolean takeRateLimit() {
        long now = server.getTickCount();
        return unpromptedCooldown.map(cooldown -> cooldown.tryUse(now)).orElse(true);
    }

    // The band a batch is filed under. A kind with a band must name one; a kind without one must not name any.
    private static Optional<AffinityBand> bandFor(LineKind kind, String wire) {
        if (kind.usesBand() != (wire != null)) {
            return Optional.empty();
        }
        return wire == null ? Optional.of(AffinityBand.NONE) : AffinityBand.fromWire(wire);
    }

    // The enum constant with this wire name (lowercase on the wire), or empty when there is none.
    private static <E extends Enum<E>> Optional<E> wireValue(Class<E> type, String wire) {
        try {
            return Optional.of(Enum.valueOf(type, wire.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }

    // Logs the refusal reason (never the chat text), so a missing reply can be found in the game log.
    private void reject(String requestId, String reason) {
        Machiavillager.LOGGER.info("action {} rejected: {}", requestId, reason);
        bridge.send(new ActionStatus.Rejected(requestId, reason));
    }
}
