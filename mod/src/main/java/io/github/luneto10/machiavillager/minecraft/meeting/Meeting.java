package io.github.luneto10.machiavillager.minecraft.meeting;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.debt.DebtOwed;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Phrase;
import io.github.luneto10.machiavillager.domain.debt.RequestAsk;
import io.github.luneto10.machiavillager.domain.debt.RequestNews;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.behavior.SummonBlocker;
import io.github.luneto10.machiavillager.domain.bridge.MeetingNeededEvent;
import io.github.luneto10.machiavillager.domain.bridge.MeetingReplyEvent;
import io.github.luneto10.machiavillager.domain.lines.AffinityBand;
import io.github.luneto10.machiavillager.domain.lines.LineKind;
import io.github.luneto10.machiavillager.domain.meeting.AskWindow;
import io.github.luneto10.machiavillager.domain.meeting.Briefing;
import io.github.luneto10.machiavillager.domain.meeting.MeetingFormat;
import io.github.luneto10.machiavillager.domain.meeting.MeetingFormats;
import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;
import io.github.luneto10.machiavillager.domain.meeting.MeetingEffects;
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
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.lines.NpcLines;
import io.github.luneto10.machiavillager.minecraft.notice.NoticePayload;
import io.github.luneto10.machiavillager.minecraft.notice.NoticeStyle;
import io.github.luneto10.machiavillager.minecraft.notice.Notices;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import io.github.luneto10.machiavillager.minecraft.npc.SafeTeleport;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import io.github.luneto10.machiavillager.minecraft.world.Players;
import io.github.luneto10.machiavillager.minecraft.world.VillageFinder;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
    // Last resort: said only when no pooled rude line is ready, so the exit never waits for the AI.
    private static final String FALLBACK_RUDE_LINE = "How rude.";
    private static final String SUMMON_TITLE = "Machiavillager";
    private static final Phrase SUMMON_BODY = new Phrase("is summoning you", "está chamando você");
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
    // The player the talk gossips about, null when it does not; set with the agenda, at the warning.
    private String gossipAbout;
    // What the player still owes him, null when nothing: set with the agenda, like gossipAbout.
    private DebtOwed debt;
    // The new request the talk asks for, null when it asks none: set with the agenda, like debt.
    private RequestAsk request;
    // The news of the player's last request, null when none: sent once, then cleared.
    private RequestNews lastRequest;
    // True once the backend was asked for the talk; the question is only put when it was.
    private boolean talkRequested;
    // The question turn is used once: after it, the held closing line is spoken and the meeting ends.
    private boolean asked;
    // True when the floor is open to any reply, not to the closing question; the exchanges and his lines so far.
    private boolean floorOpen;
    private int exchanges;
    private final List<String> exchangeLines = new ArrayList<>();
    // True when the backend's talk arrived, so the floor can open after it.
    private boolean scripted;
    // The player's answer, set on the server thread by the chat hook; null until it comes.
    private String answerText;
    // A mood change from the reply, read by the brain once; null when the reply changes nothing.
    private Mood pendingMood;

    // True when he calls the player in to tell them something: fixed lines, nothing asked of them or the backend.
    private boolean telling;

    private Meeting(UUID target, Mood mood) {
        this.target = target;
        this.mood = mood;
    }

    /** A new meeting with this player, in this mood. Nothing happens until the first tick. */
    public static Meeting start(UUID target, Mood mood) {
        return new Meeting(Objects.requireNonNull(target, "target"), Objects.requireNonNull(mood, "mood"));
    }

    /** A meeting to tell the player what waits for them in {@link Tellings}. */
    public static Meeting telling(UUID target, Mood mood) {
        Meeting meeting = start(target, mood);
        meeting.telling = true;
        return meeting;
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
    public boolean tick(MeetingContext context) {
        // Looked up every tick: he may have logged out or died since the last one.
        ServerPlayer player = Players.online(context.level(), target);
        if (player == null || !player.isAlive()) {
            release();
            return false;
        }

        totalTicks++;
        boolean active = state == State.WARNING ? tickWarning(context, player) : tickTalk(context, player);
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
        ServerPlayer player = Players.online(level, target);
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

    // The one place that reads each bridge locator, so the rest of the meeting never touches BridgeLifecycle.
    private static Optional<MeetingReplies> replies() {
        return BridgeLifecycle.meetingReplies();
    }

    private static Optional<MeetingScripts> scripts() {
        return BridgeLifecycle.meetingScripts();
    }

    private static Optional<NpcLines> linePools() {
        return BridgeLifecycle.lines();
    }

    private void enter(State next) {
        state = next;
        ticksInState = 0;
    }

    private boolean sendHome(ServerPlayer player) {
        returnPoint.sendBack(player);
        return false;
    }

    // Closes the answer window and forgets any reply still awaited, so nothing from this meeting is taken later.
    private void release() {
        MeetingAnswers.close();
        replies().ifPresent(replies -> replies.cancel(meetingId));
    }

    /** Calls the summons off before the pull. Silent toward the player: the card just goes away. */
    private void cancelWarning(ServerPlayer player, SummonBlocker blocker) {
        // The reason goes to the server log only, so a refused summons can be traced without telling the player.
        Machiavillager.LOGGER.info("Summon of {} cancelled: {}", player.getPlainTextName(), blocker);
        Notices.show(player, NoticePayload.hide());
    }

    private boolean tickWarning(MeetingContext context, ServerPlayer player) {
        // The card is sent once, on the first tick; the client counts the seconds down by itself.
        if (ticksInState == FIRST_TICK) {
            Notices.show(player, new NoticePayload(
                    NoticeStyle.SUMMON,
                    SUMMON_TITLE,
                    SUMMON_BODY.in(context.data().npcLanguage().orElse(NpcLanguage.ENGLISH)),
                    MeetingRules.WARNING_TICKS));
            // Asked once, now: the talk has the whole warning to arrive, and the pull may wait a little more for it.
            if (!telling) {
                requestTalk(context, player);
            }
        }

        // Once a second: a fight or a flight that starts during the warning cancels the summons.
        if (ticksInState % TICKS_PER_SECOND == 0) {
            Optional<SummonBlocker> refusal = context.blocker().get();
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
        return pull(context, player);
    }

    private boolean pull(MeetingContext context, ServerPlayer player) {
        // Same landing rule as his dog teleport: a safe block next to him, or his exact spot while he is grounded.
        Optional<Vec3> landing = SafeTeleport.landingNear(context.npc(), context.npc(), SUMMON_MIN_RING);
        if (landing.isEmpty()) {
            cancelWarning(player, SummonBlocker.NO_ROOM);
            return false;
        }

        // Remember exactly where he stands before moving him, so the way back is exact.
        returnPoint = ReturnPoint.of(player);
        Vec3 at = landing.get();
        player.teleportTo(context.level(), at.x, at.y, at.z, Set.of(), player.getYRot(), player.getXRot(), true);

        // The warning ends the moment he pulls, so the card goes now rather than when its timer runs out.
        Notices.show(player, NoticePayload.hide());

        startAgenda(context, player);
        enter(State.MEETING);
        return true;
    }

    // True once the backend's talk for this meeting is stored. False while the bridge is off, so nothing is waited for.
    private boolean scriptStored() {
        return scripts().map(talks -> talks.isStored(meetingId)).orElse(false);
    }

    // Builds the agenda once and asks the backend for the whole talk. Nothing is waited for: a link that is down
    // means no talk, and the meeting keeps its fallback lines.
    private void requestTalk(MeetingContext context, ServerPlayer player) {
        StoryData data = context.data();
        Optional<Plan.Target> village = MeetingRequests.talkedVillage(data, context.villages());

        // The domain decides which topics come up; the same topics are asked for and later spoken.
        gossipAbout = MeetingRequests.gossipAbout(context.level(), data, target);
        debt = MeetingRequests.debtOf(data, target);
        request = MeetingRequests.requestAsk(context.level(), data, target);
        lastRequest = MeetingRequests.takeNews(data, target);
        Briefing briefing = MeetingRequests.briefing(data, target, village.isPresent(), gossipAbout, debt, request);
        MeetingFormat format =
                MeetingFormats.pick(briefing, data.recentFormats(), context.level().getRandom()::nextDouble);
        data.recordFormat(format);
        agenda = format.shape(SummonAgenda.build(briefing));
        MeetingNeededEvent event = MeetingRequests.needed(
                meetingId, mood, player, target, data, agenda, village, gossipAbout, debt, request, lastRequest, format);

        // Registered only once the request is queued, so a talk is never awaited for a meeting nobody asked.
        talkRequested = BridgeLifecycle.requestMeeting(event);
        if (talkRequested) {
            scripts().ifPresent(talks -> talks.expect(meetingId, agenda));
            // Logged by id and topic count only, never the text.
            Machiavillager.LOGGER.info("meeting_needed sent id={} topics={}", meetingId, agenda.size());
        }
    }

    private void startAgenda(MeetingContext context, ServerPlayer player) {
        if (telling) {
            lines = Tellings.deliver(player);
            queue = new SpeechQueue(lines);
            return;
        }
        // Read once, so the whole agenda talks about the same facts.
        StoryData data = context.data();
        Phase phase = data.progress().phase();
        Optional<Plan.Target> village = MeetingRequests.talkedVillage(data, context.villages());
        int affinity = data.relationships().affinityOf(target);

        // A talk that arrived in time is used once; one that comes later finds no id and is dropped.
        List<String> script = scripts().flatMap(talks -> talks.take(meetingId)).orElse(List.of());
        scripted = !script.isEmpty();
        // Each topic may speak a pooled line in his band of the affinity; a topic with no pool uses its fixed text.
        AffinityBand band = AffinityBand.of(affinity);
        lines = AgendaLines.render(
                agenda,
                player.getPlainTextName(),
                phase,
                village,
                affinity,
                gossipAbout,
                debt,
                request,
                script,
                topic -> TopicLineKind.of(topic).flatMap(kind -> linePools()
                        .flatMap(pools -> pools.takeScripted(kind, phase, mood, band))));
        queue = new SpeechQueue(lines);
    }

    private boolean tickTalk(MeetingContext context, ServerPlayer player) {
        // He keeps his eyes on the player; the meeting goal already stops his walking.
        context.npc().getLookControl().setLookAt(player);

        // A portal mid-meeting ends it politely: distances across dimensions mean nothing.
        if (player.level() != context.npc().level()) {
            return sendHome(player);
        }

        // Walking off mid-meeting is rude: it costs affinity and ends the talk right there.
        if (context.npc().distanceTo(player) > MeetingRules.LEAVE_DISTANCE) {
            NpcSpeech.tellPrivately(context.npc(), player, rudeLine(context.data()));
            StoryData data = context.data();
            data.setRelationships(MeetingEffects.afterRudeExit(data.relationships(), target));
            return sendHome(player);
        }

        // Safety cap: a meeting never runs forever, even if the agenda or the question stalls.
        if (totalTicks > MeetingRules.MAX_MEETING_TICKS) {
            return sendHome(player);
        }

        return switch (state) {
            case MEETING -> speakNext(context, player);
            case ASKING -> tickAsking(context, player);
            default -> tickWaitingReply(context.data(), context.level().getGameTime());
        };
    }

    // Taken before the affinity loss, so the line fits how he felt about the player when they walked away. An empty
    // pool has already queued its refill; this exit never waits for it.
    private String rudeLine(StoryData data) {
        AffinityBand band = AffinityBand.of(data.relationships().affinityOf(target));
        return linePools()
                .flatMap(pools -> pools.takeScripted(LineKind.MEETING_RUDE, data.progress().phase(), mood, band))
                .orElse(FALLBACK_RUDE_LINE);
    }

    private boolean speakNext(MeetingContext context, ServerPlayer player) {
        if (queue.finished()) {
            return sendHome(player);
        }

        // The question has been read and only the closing line is left: he holds it and waits for the answer.
        if (questionReadNow()) {
            startAsking(context.data());
            return true;
        }

        // Each line gets as long as it takes to read, so nothing scrolls past unread.
        // What he calls someone in to tell them is said out loud, so whoever stands near hears it too.
        queue.tick().ifPresent(line -> {
            if (telling) {
                NpcSpeech.say(context.npc(), line);
                return;
            }
            NpcSpeech.tellPrivately(context.npc(), player, line);
        });
        return true;
    }

    private boolean questionReadNow() {
        // The closing question holds the floor by itself; a talk written by the backend opens it for a free exchange.
        return !asked
                && talkRequested
                && (AskWindow.endsWithQuestion(agenda) || scripted)
                && queue.remaining() == 1
                && !queue.reading();
    }

    // Opens the answer window for this player: the next chat line of theirs is the answer.
    private void startAsking(StoryData data) {
        enter(State.ASKING);
        asked = true;
        floorOpen = !AskWindow.endsWithQuestion(agenda);
        // The question is out: his scheme is fixed from now on. Saved once, and a plan that is already locked is left alone.
        if (!floorOpen) {
            data.lockPlan();
        }
        MeetingAnswers.open(target, meetingId, this::onAnswer);
        // Logged by id and kind only, never what is said.
        Machiavillager.LOGGER.info("meeting floor open id={} open={}", meetingId, floorOpen);
    }

    // The player may type while he still speaks: that line is kept and sent the moment the floor opens again.
    private void holdFloorWhileHeSpeaks() {
        if (asked) {
            MeetingAnswers.close();
            return;
        }
        MeetingAnswers.open(target, meetingId, this::onAnswer);
    }

    // Server thread, handed over by the chat hook. Only the first answer is kept: while he asks, or in a free exchange
    // while he speaks.
    private void onAnswer(String text) {
        if ((state == State.ASKING || floorOpen) && answerText == null) {
            answerText = text;
        }
    }

    // While he asks: the answer goes to the backend once it came, or the window closes and the closing line is read.
    private boolean tickAsking(MeetingContext context, ServerPlayer player) {
        ticksInState++;
        if (answerText != null) {
            String text = answerText;
            answerText = null;
            return sendReply(context.data(), player, text);
        }
        if (AskWindow.elapsed(ticksInState, AskWindow.ASK_WINDOW_TICKS)) {
            // Silence: the held closing line is spoken next, with no effects.
            MeetingAnswers.close();
            enter(State.MEETING);
        }
        return true;
    }

    // Sends the answer to the backend without waiting for the link: a blank answer or a link that is down means silence.
    private boolean sendReply(StoryData data, ServerPlayer player, String typed) {
        MeetingAnswers.close();
        Optional<String> text = MeetingTalk.playerText(typed);
        if (text.isEmpty()) {
            enter(State.MEETING);
            return true;
        }
        // What he already said, without the closing line the reply will replace.
        List<String> spoken = new ArrayList<>(lines.subList(0, lines.size() - 1));
        spoken.addAll(exchangeLines);
        MeetingReplyEvent event =
                MeetingRequests.reply(meetingId, mood, player, target, data, text.get(), spoken, floorOpen);
        if (!BridgeLifecycle.requestMeetingReply(event)) {
            Machiavillager.LOGGER.info("meeting_reply not sent, link down: id={}", meetingId);
            enter(State.MEETING);
            return true;
        }
        // Logged by id only: the answer text never reaches the log.
        Machiavillager.LOGGER.info("meeting_reply sent id={}", meetingId);
        enter(State.WAITING_REPLY);
        return true;
    }

    // While the backend thinks: its line replaces the closing line and applies the effects once, or the wait times out.
    private boolean tickWaitingReply(StoryData data, long nowTicks) {
        ticksInState++;
        Optional<MeetingReplies.Reply> reply = replies().flatMap(replies -> replies.take(meetingId));
        if (reply.isPresent()) {
            applyReply(data, reply.get(), nowTicks);
            return true;
        }
        if (AskWindow.elapsed(ticksInState, AskWindow.REPLY_WAIT_TICKS)) {
            // Silence from the backend: no effects, the held closing line is spoken.
            replies().ifPresent(replies -> replies.cancel(meetingId));
            enter(State.MEETING);
        }
        return true;
    }

    // The backend's line replaces the closing line; stance, affinity, independence and mood change once, here.
    private void applyReply(StoryData data, MeetingReplies.Reply reply, long nowTicks) {
        // A free exchange changes nothing but the talk: his line, then the closing again once the floor is spent.
        if (floorOpen) {
            exchangeLines.add(reply.line());
            exchanges++;
            queue = new SpeechQueue(List.of(reply.line(), lines.get(lines.size() - 1)));
            asked = reply.end() || exchanges >= AskWindow.MAX_EXCHANGES;
            holdFloorWhileHeSpeaks();
            enter(State.MEETING);
            Machiavillager.LOGGER.info("meeting exchange id={} round={} end={}", meetingId, exchanges, reply.end());
            return;
        }
        Relationships before = data.relationships();
        Relationships after = MeetingEffects.afterAnswer(before, target, reply.answer(), nowTicks);
        data.setRelationships(after);
        logIndependenceChange(before.independence(), after.independence(), reply.answer());
        pendingMood = reply.answer().moodAfter().orElse(null);
        // Whatever line is still queued (the reply now) is said next, back in the speaking state.
        queue = new SpeechQueue(List.of(reply.line()));
        enter(State.MEETING);
        // Logged by id and answer only, never the line.
        Machiavillager.LOGGER.info("meeting reply applied id={} answer={}", meetingId, Wire.name(reply.answer()));
    }

    // Logged by player id and numbers only: the answer text and the line never reach the log.
    private void logIndependenceChange(int from, int to, MeetingAnswer answer) {
        if (from == to) {
            return;
        }
        String reason = answer == MeetingAnswer.REFUSE ? "refused_plan" : "accepted_plan";
        Machiavillager.LOGGER.info("independence {} -> {} reason={} player={}", from, to, reason, target);
    }
}
