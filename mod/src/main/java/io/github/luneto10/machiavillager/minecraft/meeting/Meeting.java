package io.github.luneto10.machiavillager.minecraft.meeting;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.behavior.StanceRules;
import io.github.luneto10.machiavillager.domain.behavior.SummonBlocker;
import io.github.luneto10.machiavillager.domain.bridge.EventIds;
import io.github.luneto10.machiavillager.domain.bridge.MeetingNeededEvent;
import io.github.luneto10.machiavillager.domain.bridge.MeetingReplyEvent;
import io.github.luneto10.machiavillager.domain.bridge.MeetingVillage;
import io.github.luneto10.machiavillager.domain.lines.AffinityBand;
import io.github.luneto10.machiavillager.domain.meeting.AskWindow;
import io.github.luneto10.machiavillager.domain.meeting.Briefing;
import io.github.luneto10.machiavillager.domain.meeting.MeetingReplies;
import io.github.luneto10.machiavillager.domain.meeting.MeetingRules;
import io.github.luneto10.machiavillager.domain.meeting.MeetingScripts;
import io.github.luneto10.machiavillager.domain.meeting.MeetingTalk;
import io.github.luneto10.machiavillager.domain.meeting.ScriptWait;
import io.github.luneto10.machiavillager.domain.meeting.SummonAgenda;
import io.github.luneto10.machiavillager.domain.meeting.Topic;
import io.github.luneto10.machiavillager.domain.meeting.TopicLineKind;
import io.github.luneto10.machiavillager.domain.speech.SpeechQueue;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.PlanRules;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import io.github.luneto10.machiavillager.minecraft.notice.NoticePayload;
import io.github.luneto10.machiavillager.minecraft.notice.NoticeStyle;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.notice.Notices;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import io.github.luneto10.machiavillager.minecraft.npc.SafeTeleport;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import io.github.luneto10.machiavillager.minecraft.world.VillageFinder;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

/**
 * One summoned meeting with ONE player. He warns them, pulls them to a safe spot next to him, talks through
 * the agenda, asks the closing question when the agenda has one, then sends them back. The brain ticks it every
 * server tick. Server side only.
 */
public final class Meeting {
    private static final int TICKS_PER_SECOND = 20;
    // Only his own tile is skipped, so the player may land right next to him.
    private static final int SUMMON_MIN_RING = 1;
    private static final String RUDE_LINE = "How rude.";
    private static final String SUMMON_TITLE = "Machiavillager";
    private static final String SUMMON_BODY = "is summoning you";
    private static final int FIRST_TICK = 0;

    /** Warning first, then talking. Talking has a question turn: asking for an answer, then waiting for the reply. */
    private enum State { WARNING, MEETING, ASKING, WAITING_REPLY }

    private final UUID target;
    // His mood when the summons began; the agenda lines are said in it.
    private final Mood mood;
    private State state = State.WARNING;
    // Ticks spent in the current state; reset whenever the state changes.
    private int ticksInState;
    // Ticks since the summons started, across all states: the safety cap counts this one.
    private int totalTicks;
    // Paces the agenda lines; empty until the agenda is built when the player arrives.
    private SpeechQueue queue = new SpeechQueue(List.of());
    // Set when he pulls the player; null during the warning, while the player has not moved yet.
    private ReturnPoint returnPoint;
    // Names the talk the backend writes for this meeting; the same id goes out with the request and comes back.
    private final String meetingId = MeetingScripts.newMeetingId();
    // The topics asked for at the warning; the talk and the spoken agenda both follow them. Empty until the warning.
    private List<Topic> agenda = List.of();
    // The spoken line of each agenda topic, in order. Filled with the agenda when the player arrives.
    private List<String> lines = List.of();
    // True once the backend was asked for the talk; the question is only put when it was.
    private boolean talkRequested;
    // The question turn is used once: after it, the held closing line is spoken and the meeting ends.
    private boolean asked;
    // The player's answer, set on the server thread by the chat hook; null until it comes.
    private String answerText;
    // A mood change from the reply, read by the brain once; null when the reply changes nothing.
    private Mood pendingMood;

    private Meeting(UUID target, Mood mood) {
        this.target = target;
        this.mood = mood;
    }

    /** A new meeting with this player, in this mood. Nothing happens until the first tick. */
    public static Meeting start(UUID target, Mood mood) {
        return new Meeting(Objects.requireNonNull(target, "target"), Objects.requireNonNull(mood, "mood"));
    }

    /** The player this meeting is about. */
    public UUID target() {
        return target;
    }

    /** True while the meeting talks: he holds still and looks at the player, including while he waits for an answer. */
    public boolean inMeeting() {
        return state != State.WARNING;
    }

    /** True once he has pulled the player. A meeting called off before the pull never does. */
    public boolean pulled() {
        return returnPoint != null;
    }

    /** The mood change from the player's reply, empty when there is none. Taken once: the brain applies it. */
    public Optional<Mood> takeMoodChange() {
        Optional<Mood> change = Optional.ofNullable(pendingMood);
        pendingMood = null;
        return change;
    }

    /**
     * Advances the meeting by one tick. Returns true while it is still active. A player who logged out or
     * died ends it silently, since there is nobody left to talk to.
     */
    public boolean tick(
            PathfinderMob npc,
            ServerLevel level,
            StoryData data,
            VillageFinder villages,
            Supplier<Optional<SummonBlocker>> blocker) {
        // Looked up every tick: he may have logged out or died since the last one.
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(target);
        if (player == null || !player.isAlive()) {
            release();
            return false;
        }

        totalTicks++;
        boolean active = state == State.WARNING
                ? tickWarning(npc, level, player, data, villages, blocker)
                : tickTalk(npc, player, data);
        // The window and the reply slot are only open while the meeting is alive.
        if (!active) {
            release();
        }
        return active;
    }

    /**
     * Ends the meeting now. If he already pulled the player, the player is sent back at once, so a meeting
     * cut short by the NPC being removed does not strand them away from home.
     */
    public void abort(ServerLevel level) {
        release();
        // Logged out: nobody to send back and no card to hide.
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(target);
        if (player == null) {
            return;
        }

        // Still warning: the player never moved, so only the card has to go.
        if (returnPoint == null) {
            Notices.show(player, NoticePayload.hide());
            return;
        }
        returnPoint.sendBack(player);
    }

    // Closes the answer window and forgets any reply still awaited, so nothing from this meeting is taken later.
    private void release() {
        MeetingAnswers.close();
        BridgeLifecycle.meetingReplies().ifPresent(replies -> replies.cancel(meetingId));
    }

    /** Calls the summons off before the pull. Silent toward the player: the card just goes away. */
    private void cancelWarning(ServerPlayer player, SummonBlocker blocker) {
        // The reason goes to the server log only, so a refused summons can be traced without telling the player.
        Machiavillager.LOGGER.info("Summon of {} cancelled: {}", player.getPlainTextName(), blocker);
        Notices.show(player, NoticePayload.hide());
    }

    private boolean tickWarning(
            PathfinderMob npc,
            ServerLevel level,
            ServerPlayer player,
            StoryData data,
            VillageFinder villages,
            Supplier<Optional<SummonBlocker>> blocker) {
        // The card is sent once, on the first tick; the client counts the seconds down by itself.
        if (ticksInState == FIRST_TICK) {
            Notices.show(player, new NoticePayload(
                    NoticeStyle.SUMMON, SUMMON_TITLE, SUMMON_BODY, MeetingRules.WARNING_TICKS));
            // Asked once, now: the talk has the whole warning to arrive, and the pull may wait a little more for it.
            requestTalk(player, data, villages);
        }

        // Once a second: a fight or a flight that starts during the warning cancels the summons.
        if (ticksInState % TICKS_PER_SECOND == 0) {
            Optional<SummonBlocker> refusal = blocker.get();
            if (refusal.isPresent()) {
                cancelWarning(player, refusal.get());
                return false;
            }
        }

        // Still counting down: nothing moves yet. Past the warning the pull may wait for the talk, but only so long.
        ticksInState++;
        int extraTicks = ticksInState - MeetingRules.WARNING_TICKS;
        // The decision is pure; the cancel checks above still run on every tick of this wait.
        boolean ready = ScriptWait.shouldPull(
                ticksInState, MeetingRules.WARNING_TICKS, talkRequested, scriptStored(), extraTicks);
        if (!ready) {
            return true;
        }
        return pull(npc, level, player, data, villages);
    }

    private boolean pull(
            PathfinderMob npc, ServerLevel level, ServerPlayer player, StoryData data, VillageFinder villages) {
        // Same landing rule as his dog teleport: a safe block next to him, or his exact spot while he is grounded.
        Optional<Vec3> landing = SafeTeleport.landingNear(npc, npc, SUMMON_MIN_RING);
        if (landing.isEmpty()) {
            cancelWarning(player, SummonBlocker.NO_ROOM);
            return false;
        }

        // Remember exactly where he stands before moving him, so the way back is exact.
        returnPoint = ReturnPoint.of(player);
        Vec3 at = landing.get();
        player.teleportTo(level, at.x, at.y, at.z, Set.of(), player.getYRot(), player.getXRot(), true);

        // The warning ends the moment he pulls, so the card goes now rather than when its timer runs out.
        Notices.show(player, NoticePayload.hide());

        // The agenda is built once, from the facts at the moment the player arrives.
        startAgenda(player, data, villages);
        state = State.MEETING;
        ticksInState = 0;
        return true;
    }

    // True once the backend's talk for this meeting is stored. False while the bridge is off, so nothing is waited for.
    private boolean scriptStored() {
        return BridgeLifecycle.meetingScripts().map(talks -> talks.isStored(meetingId)).orElse(false);
    }

    // Builds the agenda once and asks the backend for the whole talk. Nothing is waited for: a link that is down
    // means no talk, and the meeting keeps its fallback lines.
    private void requestTalk(ServerPlayer player, StoryData data, VillageFinder villages) {
        Phase phase = data.progress().phase();
        Optional<BlockPos> village = talkedVillage(data, villages);
        int affinity = data.relationships().affinityOf(target);
        int independence = data.relationships().independence();

        // The domain decides which topics come up; the same topics are asked for and later spoken.
        agenda = SummonAgenda.build(new Briefing(
                phase, village.isPresent(), affinity, independence, data.stanceOf(target), planReady(data)));
        MeetingNeededEvent event = new MeetingNeededEvent(
                EventIds.newEventId(),
                Instant.now(),
                meetingId,
                player.getPlainTextName(),
                lower(phase.name()),
                lower(mood.name()),
                affinity,
                independence,
                data.stanceOf(target),
                agenda,
                village.map(at -> new MeetingVillage(at.getX(), at.getZ())).orElse(null),
                planScheme(data));
        // Registered only once the request is queued, so a talk is never awaited for a meeting nobody asked.
        talkRequested = BridgeLifecycle.requestMeeting(event);
        if (talkRequested) {
            BridgeLifecycle.meetingScripts().ifPresent(talks -> talks.expect(meetingId, agenda));
            // Logged by id and topic count only, never the text.
            Machiavillager.LOGGER.info("meeting_needed sent id={} topics={}", meetingId, agenda.size());
        }
    }

    private void startAgenda(ServerPlayer player, StoryData data, VillageFinder villages) {
        // Read once, so the whole agenda talks about the same facts.
        Phase phase = data.progress().phase();
        Optional<BlockPos> village = talkedVillage(data, villages);
        int affinity = data.relationships().affinityOf(target);

        // A talk that arrived in time is used once; one that comes later finds no id and is dropped.
        List<String> script = BridgeLifecycle.meetingScripts()
                .flatMap(talks -> talks.take(meetingId))
                .orElse(List.of());
        // Each topic may speak a pooled line in his band of the affinity; a topic with no pool uses its fixed text.
        AffinityBand band = AffinityBand.of(affinity);
        lines = AgendaLines.render(
                agenda,
                player.getPlainTextName(),
                phase,
                village,
                affinity,
                script,
                topic -> TopicLineKind.of(topic).flatMap(kind -> BridgeLifecycle.lines()
                        .flatMap(pools -> pools.takeScripted(kind, phase, mood, band))));
        queue = new SpeechQueue(lines);
    }

    private static String lower(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    // The village he talks about: the plan's target first, so a restart keeps it; the last one found otherwise.
    private static Optional<BlockPos> talkedVillage(StoryData data, VillageFinder villages) {
        return data.plan()
                .flatMap(Plan::target)
                .map(spot -> new BlockPos(spot.x(), 0, spot.z()))
                .or(villages::lastKnown);
    }

    // The question needs his plan with a target: only then the closing question is in the agenda.
    private static boolean planReady(StoryData data) {
        return data.plan().filter(PlanRules::hasTarget).isPresent();
    }

    // The scheme goes out only once his plan exists; without one the key is left out, never sent as null.
    private static Scheme planScheme(StoryData data) {
        return data.plan().map(Plan::scheme).orElse(null);
    }

    // The talk state: he speaks the agenda, then waits for the answer or waits for the backend's reply.
    private boolean tickTalk(PathfinderMob npc, ServerPlayer player, StoryData data) {
        // He keeps his eyes on the player; the meeting goal already stops his walking.
        npc.getLookControl().setLookAt(player);

        // A portal mid-meeting ends it politely: distances across dimensions mean nothing.
        if (player.level() != npc.level()) {
            returnPoint.sendBack(player);
            return false;
        }

        // Walking off mid-meeting is rude: it costs affinity and ends the talk right there.
        if (npc.distanceTo(player) > MeetingRules.LEAVE_DISTANCE) {
            NpcSpeech.tellPrivately(npc, player, RUDE_LINE);
            loseAffinity(data);
            returnPoint.sendBack(player);
            return false;
        }

        // Safety cap: a meeting never runs forever, even if the agenda or the question stalls.
        if (totalTicks > MeetingRules.MAX_MEETING_TICKS) {
            returnPoint.sendBack(player);
            return false;
        }

        if (state == State.MEETING) {
            return speakNext(npc, player, data);
        }
        if (state == State.ASKING) {
            return tickAsking(player, data);
        }
        return tickWaitingReply(data);
    }

    private boolean speakNext(PathfinderMob npc, ServerPlayer player, StoryData data) {
        // Agenda spoken and the closing line read: the player goes home.
        if (queue.finished()) {
            returnPoint.sendBack(player);
            return false;
        }

        // The question has been read and only the closing line is left: he holds it and waits for the answer.
        if (questionReadNow()) {
            startAsking(data);
            return true;
        }

        // Each line gets as long as it takes to read, so nothing scrolls past unread.
        queue.tick().ifPresent(line -> NpcSpeech.tellPrivately(npc, player, line));
        return true;
    }

    // True at the moment the question's line has been read and the closing line is the only one left unsaid.
    private boolean questionReadNow() {
        return !asked
                && talkRequested
                && AskWindow.endsWithQuestion(agenda)
                && queue.remaining() == 1
                && !queue.reading();
    }

    // Opens the answer window for this player: the next chat line of theirs is the answer.
    private void startAsking(StoryData data) {
        state = State.ASKING;
        ticksInState = 0;
        asked = true;
        // The question is out: his scheme is fixed from now on. Saved once, and a plan that is already locked is left alone.
        data.lockPlan();
        MeetingAnswers.open(target, meetingId, this::onAnswer);
    }

    // Server thread, handed over by the chat hook. Only the first answer while he asks is kept.
    private void onAnswer(String text) {
        if (state == State.ASKING && answerText == null) {
            answerText = text;
        }
    }

    // While he asks: the answer goes to the backend once it came, or the window closes and the closing line is read.
    private boolean tickAsking(ServerPlayer player, StoryData data) {
        ticksInState++;
        if (answerText != null) {
            String text = answerText;
            answerText = null;
            return sendReply(player, data, text);
        }
        if (AskWindow.elapsed(ticksInState, AskWindow.ASK_WINDOW_TICKS)) {
            // Silence: the held closing line is spoken next, with no effects.
            MeetingAnswers.close();
            enterMeeting();
        }
        return true;
    }

    // Sends the answer to the backend without waiting for the link: a blank answer or a link that is down means silence.
    private boolean sendReply(ServerPlayer player, StoryData data, String typed) {
        MeetingAnswers.close();
        Optional<String> text = MeetingTalk.playerText(typed);
        if (text.isEmpty()) {
            enterMeeting();
            return true;
        }
        Relationships relationships = data.relationships();
        MeetingReplyEvent event = new MeetingReplyEvent(
                EventIds.newEventId(),
                Instant.now(),
                meetingId,
                player.getPlainTextName(),
                lower(data.progress().phase().name()),
                lower(mood.name()),
                relationships.affinityOf(target),
                relationships.independence(),
                data.stanceOf(target),
                text.get(),
                MeetingTalk.fit(lines.subList(0, lines.size() - 1)),
                planScheme(data));
        if (!BridgeLifecycle.requestMeetingReply(event)) {
            Machiavillager.LOGGER.info("meeting_reply not sent, link down: id={}", meetingId);
            enterMeeting();
            return true;
        }
        // Logged by id only: the answer text never reaches the log.
        Machiavillager.LOGGER.info("meeting_reply sent id={}", meetingId);
        state = State.WAITING_REPLY;
        ticksInState = 0;
        return true;
    }

    // While the backend thinks: its line replaces the closing line and applies the effects once, or the wait times out.
    private boolean tickWaitingReply(StoryData data) {
        ticksInState++;
        Optional<MeetingReplies.Reply> reply =
                BridgeLifecycle.meetingReplies().flatMap(replies -> replies.take(meetingId));
        if (reply.isPresent()) {
            applyReply(data, reply.get());
            return true;
        }
        if (AskWindow.elapsed(ticksInState, AskWindow.REPLY_WAIT_TICKS)) {
            // Silence from the backend: no effects, the held closing line is spoken.
            BridgeLifecycle.meetingReplies().ifPresent(replies -> replies.cancel(meetingId));
            enterMeeting();
        }
        return true;
    }

    // The backend's line replaces the closing line; stance, affinity and mood change once, here.
    private void applyReply(StoryData data, MeetingReplies.Reply reply) {
        Relationships relationships = data.relationships();
        Commitment next = StanceRules.apply(relationships.commitmentOf(target), reply.answer());
        int affinity = relationships.affinityOf(target) + reply.answer().affinityDelta();
        data.setRelationships(relationships.withAffinity(target, affinity).withCommitment(target, next));
        pendingMood = reply.answer().moodAfter().orElse(null);
        queue = new SpeechQueue(List.of(reply.line()));
        enterMeeting();
        // Logged by id and answer only, never the line.
        Machiavillager.LOGGER.info("meeting reply applied id={} answer={}", meetingId, reply.answer().wireName());
    }

    // Back to speaking the agenda: whatever line is still queued (the held closing line, or the reply) is said next.
    private void enterMeeting() {
        state = State.MEETING;
        ticksInState = 0;
    }

    private void loseAffinity(StoryData data) {
        Relationships relationships = data.relationships();
        int lowered = relationships.affinityOf(target) - MeetingRules.RUDE_EXIT_AFFINITY_LOSS;
        data.setRelationships(relationships.withAffinity(target, lowered));
    }
}
