package io.github.luneto10.machiavillager.minecraft.meeting;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.behavior.SummonBlocker;
import io.github.luneto10.machiavillager.domain.bridge.EventIds;
import io.github.luneto10.machiavillager.domain.bridge.MeetingNeededEvent;
import io.github.luneto10.machiavillager.domain.bridge.MeetingVillage;
import io.github.luneto10.machiavillager.domain.lines.AffinityBand;
import io.github.luneto10.machiavillager.domain.meeting.Briefing;
import io.github.luneto10.machiavillager.domain.meeting.MeetingRules;
import io.github.luneto10.machiavillager.domain.meeting.MeetingScripts;
import io.github.luneto10.machiavillager.domain.meeting.SummonAgenda;
import io.github.luneto10.machiavillager.domain.meeting.Topic;
import io.github.luneto10.machiavillager.domain.meeting.TopicLineKind;
import io.github.luneto10.machiavillager.domain.speech.SpeechQueue;
import io.github.luneto10.machiavillager.domain.story.Phase;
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
 * the agenda, then sends them back. The brain ticks it every server tick. Server side only.
 */
public final class Meeting {
    private static final int TICKS_PER_SECOND = 20;
    // Only his own tile is skipped, so the player may land right next to him.
    private static final int SUMMON_MIN_RING = 1;
    private static final String RUDE_LINE = "How rude.";
    private static final String SUMMON_TITLE = "Machiavillager";
    private static final String SUMMON_BODY = "is summoning you";
    private static final int FIRST_TICK = 0;

    /** Warning first, then talking. */
    private enum State { WARNING, MEETING }

    private final UUID target;
    // His mood when the summons began; the agenda lines are said in it.
    private final Mood mood;
    private State state = State.WARNING;
    // Ticks spent in the current state; reset whenever the state changes.
    private int ticksInState;
    // Ticks since the summons started, across both states: the safety cap counts this one.
    private int totalTicks;
    // Paces the agenda lines; empty until the agenda is built when the player arrives.
    private SpeechQueue queue = new SpeechQueue(List.of());
    // Set when he pulls the player; null during the warning, while the player has not moved yet.
    private ReturnPoint returnPoint;
    // Names the talk the backend writes for this meeting; the same id goes out with the request and comes back.
    private final String meetingId = MeetingScripts.newMeetingId();
    // The topics asked for at the warning; the talk and the spoken agenda both follow them. Empty until the warning.
    private List<Topic> agenda = List.of();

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

    /** True while the meeting talks: he holds still and looks at the player. */
    public boolean inMeeting() {
        return state == State.MEETING;
    }

    /** True once he has pulled the player. A meeting called off before the pull never does. */
    public boolean pulled() {
        return returnPoint != null;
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
            return false;
        }

        totalTicks++;
        return switch (state) {
            case WARNING -> tickWarning(npc, level, player, data, villages, blocker);
            case MEETING -> tickMeeting(npc, player, data);
        };
    }

    /**
     * Ends the meeting now. If he already pulled the player, the player is sent back at once, so a meeting
     * cut short by the NPC being removed does not strand them away from home.
     */
    public void abort(ServerLevel level) {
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
            // Asked once, now: the warning is the only wait, so the talk can arrive before he speaks.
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

        // Still counting down: nothing moves yet.
        ticksInState++;
        if (ticksInState < MeetingRules.WARNING_TICKS) {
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

    // Builds the agenda once and asks the backend for the whole talk. Nothing is waited for: a link that is down
    // means no talk, and the meeting keeps its fallback lines.
    private void requestTalk(ServerPlayer player, StoryData data, VillageFinder villages) {
        Phase phase = data.progress().phase();
        Optional<BlockPos> village = villages.lastKnown();
        int affinity = data.relationships().affinityOf(target);
        int independence = data.relationships().independence();

        // The domain decides which topics come up; the same topics are asked for and later spoken.
        agenda = SummonAgenda.build(new Briefing(phase, village.isPresent(), affinity, independence));
        MeetingNeededEvent event = new MeetingNeededEvent(
                EventIds.newEventId(),
                Instant.now(),
                meetingId,
                player.getPlainTextName(),
                lower(phase.name()),
                lower(mood.name()),
                affinity,
                independence,
                agenda,
                village.map(at -> new MeetingVillage(at.getX(), at.getZ())).orElse(null));
        // Registered only once the request is queued, so a talk is never awaited for a meeting nobody asked.
        if (BridgeLifecycle.requestMeeting(event)) {
            BridgeLifecycle.meetingScripts().ifPresent(talks -> talks.expect(meetingId, agenda));
            // Logged by id and topic count only, never the text.
            Machiavillager.LOGGER.info("meeting_needed sent id={} topics={}", meetingId, agenda.size());
        }
    }

    private void startAgenda(ServerPlayer player, StoryData data, VillageFinder villages) {
        // Read once, so the whole agenda talks about the same facts.
        Phase phase = data.progress().phase();
        Optional<BlockPos> village = villages.lastKnown();
        int affinity = data.relationships().affinityOf(target);

        // A talk that arrived in time is used once; one that comes later finds no id and is dropped.
        List<String> script = BridgeLifecycle.meetingScripts()
                .flatMap(talks -> talks.take(meetingId))
                .orElse(List.of());
        // Each topic may speak a pooled line in his band of the affinity; a pool that is not ready leaves the text.
        AffinityBand band = AffinityBand.of(affinity);
        queue = new SpeechQueue(AgendaLines.render(
                agenda,
                player.getPlainTextName(),
                phase,
                village,
                affinity,
                script,
                topic -> BridgeLifecycle.lines().flatMap(lines -> lines.takeScripted(
                        TopicLineKind.of(topic), phase, mood, band))));
    }

    private static String lower(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    private boolean tickMeeting(PathfinderMob npc, ServerPlayer player, StoryData data) {
        // He keeps his eyes on the player; the meeting goal already stops his walking.
        npc.getLookControl().setLookAt(player);

        // A portal mid-meeting ends it politely: distances across dimensions mean nothing.
        if (player.level() != npc.level()) {
            returnPoint.sendBack(player);
            return false;
        }

        // Walking off mid-meeting is rude: it costs affinity and ends the talk right there.
        if (npc.distanceTo(player) > MeetingRules.LEAVE_DISTANCE) {
            NpcSpeech.say(npc, RUDE_LINE);
            loseAffinity(data);
            returnPoint.sendBack(player);
            return false;
        }

        // Safety cap: a meeting never runs forever, even if the agenda stalls.
        if (totalTicks > MeetingRules.MAX_MEETING_TICKS) {
            returnPoint.sendBack(player);
            return false;
        }
        return speakNext(npc, player);
    }

    private boolean speakNext(PathfinderMob npc, ServerPlayer player) {
        // Agenda spoken and the closing line read: the player goes home.
        if (queue.finished()) {
            returnPoint.sendBack(player);
            return false;
        }

        // Each line gets as long as it takes to read, so nothing scrolls past unread.
        queue.tick().ifPresent(line -> NpcSpeech.say(npc, line));
        return true;
    }

    private void loseAffinity(StoryData data) {
        Relationships relationships = data.relationships();
        int lowered = relationships.affinityOf(target) - MeetingRules.RUDE_EXIT_AFFINITY_LOSS;
        data.setRelationships(relationships.withAffinity(target, lowered));
    }
}
