package io.github.luneto10.machiavillager.minecraft.bridge;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.bridge.BridgeClient;
import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.behavior.ComeAnswer;
import io.github.luneto10.machiavillager.domain.bridge.ComeToAction;
import io.github.luneto10.machiavillager.domain.behavior.RelationshipNudges;
import io.github.luneto10.machiavillager.domain.behavior.StopAnswer;
import io.github.luneto10.machiavillager.domain.bridge.DeliverBlackBookAction;
import io.github.luneto10.machiavillager.domain.army.SoldierNames;
import io.github.luneto10.machiavillager.domain.bridge.DeliverDiaryAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverGazetteAction;
import io.github.luneto10.machiavillager.minecraft.gazette.GazetteData;
import io.github.luneto10.machiavillager.minecraft.gazette.Newsstand;
import io.github.luneto10.machiavillager.domain.bridge.NameSoldierAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverLinesAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverMeetingAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverMeetingReplyAction;
import io.github.luneto10.machiavillager.domain.bridge.NpcSound;
import io.github.luneto10.machiavillager.domain.bridge.PlaySoundAction;
import io.github.luneto10.machiavillager.domain.bridge.TrackDebtAction;
import io.github.luneto10.machiavillager.domain.debt.Debt;
import io.github.luneto10.machiavillager.domain.debt.DebtRules;
import io.github.luneto10.machiavillager.domain.debt.ItemRules;
import io.github.luneto10.machiavillager.minecraft.debt.DebtItems;
import io.github.luneto10.machiavillager.domain.bridge.QueryAction;
import io.github.luneto10.machiavillager.domain.meeting.MeetingReplies;
import io.github.luneto10.machiavillager.domain.bridge.Reason;
import io.github.luneto10.machiavillager.domain.bridge.SpeakAction;
import io.github.luneto10.machiavillager.domain.bridge.StopFollowingAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverOverheardVerdictAction;
import io.github.luneto10.machiavillager.domain.bridge.SuggestRelationshipAction;
import io.github.luneto10.machiavillager.minecraft.informant.Suspicion;
import io.github.luneto10.machiavillager.domain.lines.AffinityBand;
import io.github.luneto10.machiavillager.domain.meeting.MeetingScripts;
import io.github.luneto10.machiavillager.domain.lines.LineKind;
import io.github.luneto10.machiavillager.domain.lines.LineSituation;
import io.github.luneto10.machiavillager.domain.perception.QueryRules;
import io.github.luneto10.machiavillager.domain.speech.SpeechRules;
import io.github.luneto10.machiavillager.domain.time.Cooldown;
import io.github.luneto10.machiavillager.domain.time.PerPlayerCooldown;
import io.github.luneto10.machiavillager.minecraft.lines.NpcLines;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerEntity;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.perception.Scene;
import io.github.luneto10.machiavillager.minecraft.perception.WorldPerception;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import io.github.luneto10.machiavillager.minecraft.army.SoldierEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Carries out bridge actions on the server thread: speak, suggest a relationship change, deliver lines, deliver a
 * meeting talk or reply, come to a player, stop following, and play a sound. Each request is checked in order and answered through the bridge.
 * Speech is paced one tick at a time by the {@link SpeechRunner}. Every method runs on the server thread.
 */
public final class ActionExecutor {
    // Orders cannot be spammed: the same player can call him at most once every 30 seconds.
    static final long COME_COOLDOWN_TICKS = 600;

    private final MinecraftServer server;
    private final StatusReporter status;
    private final SpeechRunner speech;
    // Applies suggested affinity changes; shared with the dev nudge command so both use the same limits.
    private final RelationshipNudger nudger;
    private final NpcLines lines;
    private final MeetingScripts scripts;
    // The one reply a meeting may await; a reply is kept only while its meeting waits for it.
    private final MeetingReplies replies;
    // Started only when he really goes, so a refused call does not use up the player's next one. Read by the
    // player_chat snapshot too, so the AI never promises a come this executor would refuse.
    private final PerPlayerCooldown comeCooldown = new PerPlayerCooldown(COME_COOLDOWN_TICKS);
    // One query per 20 ticks: the scans behind a query are bounded, but a burst of them would still add up.
    private final Cooldown queryCooldown = new Cooldown(QueryRules.RATE_LIMIT_TICKS);
    // One sound per ten seconds for the whole server, not per player: the sound is heard by everyone near him.
    private final Cooldown soundCooldown = new Cooldown(NpcSound.COOLDOWN_TICKS);
    private final WorldPerception perception = new WorldPerception();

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
        this.status = new StatusReporter(bridge);
        this.nudger = Objects.requireNonNull(nudger, "nudger");
        this.lines = Objects.requireNonNull(lines, "lines");
        this.scripts = Objects.requireNonNull(scripts, "scripts");
        this.replies = Objects.requireNonNull(replies, "replies");
        // A zero wait is a Cooldown that is always ready, which means no limit.
        Cooldown unpromptedCooldown =
                new Cooldown(SpeechRules.toTicks(Objects.requireNonNull(unpromptedWait, "unpromptedWait")));
        this.speech = new SpeechRunner(server, status, unpromptedCooldown, lastReply);
    }

    /** A speak request from the backend; see {@link SpeechRunner#speak}. */
    public void speak(SpeakAction action) {
        speech.speak(action);
    }

    /**
     * A suggested affinity change from the backend. It is instant: the limits decide, the change is written at once,
     * and the statuses say whether it was applied. Server thread only.
     */
    public void suggestRelationship(SuggestRelationshipAction action) {
        String id = action.requestId();
        RelationshipNudges.Result result = nudger.suggest(action.player(), action.affinityDelta(), action.reason());
        if (result instanceof RelationshipNudges.Rejected rejected) {
            status.rejected(id, rejected.reason());
            return;
        }
        status.succeededAtOnce(id);
    }

    /**
     * A batch of lines from the backend for one kind, phase, mood, band and situation. It is stored, never spoken here.
     * Unknown spellings, a band or a situation that does not match the kind, or too few valid lines are refused as
     * invalid_lines.
     * Server thread only.
     */
    public void deliverLines(DeliverLinesAction action) {
        String id = action.requestId();
        // Kind, phase and mood were parsed when the message was decoded; only the band can still be wrong.
        Optional<AffinityBand> band = bandFor(action.kind(), action.band());
        Optional<LineSituation> situation = situationFor(action.kind(), action.situation());
        // Short-circuit on purpose: the batch is stored only once the band and the situation are known.
        if (band.isEmpty() || situation.isEmpty()
                || !lines.deliver(
                        action.kind(), action.phase(), action.mood(), band.get(), situation.get(), action.lines())) {
            status.rejected(id, Reason.INVALID_LINES);
            return;
        }

        status.succeededAtOnce(id);
        // Logged by id and count only, never the line text.
        Machiavillager.LOGGER.info("deliver_lines id={} n={}", id, action.lines().size());
    }

    /**
     * The whole black book from the backend. It replaces every note he keeps, and is saved with the story so it
     * survives a restart. Server thread only.
     */
    public void deliverBlackBook(DeliverBlackBookAction action) {
        String id = action.requestId();
        StoryData data = StoryData.get(server);
        data.setBlackBook(action.entries());
        data.setPending(action.pending());

        status.succeededAtOnce(id);
        // Logged by id and count only, never the note text.
        Machiavillager.LOGGER.info("deliver_black_book id={} n={}", id, action.entries().size());
    }

    /**
     * The whole diary from the backend, one entry per game day. It replaces every entry he keeps, and is saved with
     * the story so it survives a restart. Server thread only.
     */
    public void deliverDiary(DeliverDiaryAction action) {
        String id = action.requestId();
        StoryData.get(server).setDiary(action.entries());

        status.succeededAtOnce(id);
        // Logged by id and count only, never the entry text.
        Machiavillager.LOGGER.info("deliver_diary id={} n={}", id, action.entries().size());
    }

    /** A new edition of the Gazette: saved with the world, then put on the lectern if the village is loaded. */
    public void deliverGazette(DeliverGazetteAction action) {
        String id = action.requestId();
        GazetteData.get(server)
                .publish(new GazetteData.Edition(action.day(), action.edition(), action.sections()));
        Newsstand.deliver(server);

        status.succeededAtOnce(id);
        // Logged by id and number only, never the text.
        Machiavillager.LOGGER.info("deliver_gazette id={} edition={}", id, action.edition());
    }

    /**
     * The backend names a soldier that has no name. An unknown soldier, one that is already named and a name that
     * breaks the rule are refused, so the backend can never rename a villager who came with a name. Server thread only.
     */
    public void nameSoldier(NameSoldierAction action) {
        String id = action.requestId();
        String name = action.name().strip();
        if (!SoldierNames.valid(name)) {
            status.rejected(id, Reason.REFUSED);
            return;
        }
        Optional<SoldierEntity> soldier = findSoldier(action.soldier());
        if (soldier.isEmpty() || soldier.get().hasCustomName()) {
            status.rejected(id, Reason.REFUSED);
            return;
        }
        soldier.get().setCustomName(Component.literal(name));
        soldier.get().setCustomNameVisible(true);
        status.succeededAtOnce(id);
        Machiavillager.LOGGER.info("name_soldier id={}", id);
    }

    private Optional<SoldierEntity> findSoldier(UUID uuid) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(uuid) instanceof SoldierEntity soldier) {
                return Optional.of(soldier);
            }
        }
        return Optional.empty();
    }

    /**
     * The backend starts a debt the named player owes him. The player must be online;
     * any other name is refused, so no debt is kept for nobody. Server thread only.
     */
    public void trackDebt(TrackDebtAction action) {
        String id = action.requestId();
        Optional<UUID> debtor = findPlayer(action.playerName());
        if (debtor.isEmpty()) {
            status.rejected(id, Reason.UNKNOWN_PLAYER);
            return;
        }

        StoryData data = StoryData.get(server);
        if (!DebtItems.exists(action.item())) {
            status.rejected(id, Reason.UNKNOWN_ITEM);
            return;
        }
        Optional<Reason> refusal = ItemRules.refusal(action.item(), action.amount(), data.progress().phase());
        if (refusal.isPresent()) {
            status.rejected(id, refusal.get());
            return;
        }

        List<Debt> updated = new ArrayList<>(data.debts());
        updated.add(DebtRules.open(
                action.goalId(),
                debtor.get(),
                action.playerName(),
                action.item(),
                action.amount(),
                action.days(),
                // World time, not the server's tick count: that one restarts at zero with the game, and a deadline must not.
                server.overworld().getGameTime()));
        data.setDebts(updated);
        status.succeededAtOnce(id);
        // Logged by id, goal and amount only: the name stays out of the log.
        Machiavillager.LOGGER.info("track_debt id={} goal={} item={} amount={}", id, action.goalId(), action.item(), action.amount());
    }

    // Online players only: the name cache asks Mojang over the network for a name it lacks, which would block the tick
    // and could match a stranger's account. A request is made face to face, so the debtor is online.
    private Optional<UUID> findPlayer(String name) {
        return Optional.ofNullable(server.getPlayerList().getPlayerByName(name)).map(ServerPlayer::getUUID);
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
            status.rejected(id, Reason.INVALID_MEETING);
            return;
        }

        status.succeededAtOnce(id);
        // Logged by id and count only, never the line text.
        Machiavillager.LOGGER.info("deliver_meeting id={} n={}", action.meetingId(), action.lines().size());
    }

    /**
     * The backend's line after the player's answer to the closing question. It is kept only while its meeting waits
     * for it; an unknown, late or repeated reply, or a bad line, is refused as invalid_meeting_reply. Server thread only.
     */
    public void deliverMeetingReply(DeliverMeetingReplyAction action) {
        String id = action.requestId();
        if (!replies.accept(action.meetingId(), action.answer(), action.line(), action.end())) {
            status.rejected(id, Reason.INVALID_MEETING_REPLY);
            return;
        }

        status.succeededAtOnce(id);
        // Logged by meeting id and answer only, never the line text.
        Machiavillager.LOGGER.info("deliver_meeting_reply id={} answer={}",
                action.meetingId(), Wire.name(action.answer()));
    }

    /** Words the informant overheard, judged by the backend; what they change is decided here. Server thread only. */
    public void deliverOverheardVerdict(DeliverOverheardVerdictAction action) {
        Suspicion.hear(server, action.player(), action.verdict());
        status.succeededAtOnce(action.requestId());
    }

    /**
     * A player asked him to come. The backend sends it only when the snapshot said he comes, but his mood or the
     * player may have changed since, so the same rule is checked again here, then the per-player cooldown.
     */
    public void comeTo(ComeToAction action) {
        String id = action.requestId();
        Optional<MachiavillagerEntity> npc = MachiavillagerLookup.find(server);
        if (npc.isEmpty()) {
            status.rejected(id, Reason.NPC_UNAVAILABLE);
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(action.player());
        if (player == null) {
            status.rejected(id, Reason.PLAYER_OFFLINE);
            return;
        }
        if (npc.get().inMeeting()) {
            status.rejected(id, Reason.BUSY);
            return;
        }
        // The same rule the snapshot used, cooldown included.
        boolean cares = StoryData.get(server).relationships().caresAbout(player.getUUID());
        ComeAnswer answer = ComeAnswer.decide(
                npc.get().mood(), cares, player.level() == npc.get().level(), cameRecently(player.getUUID()));
        if (answer != ComeAnswer.COMES) {
            status.rejected(id, answer == ComeAnswer.JUST_CAME ? Reason.RATE_LIMITED : Reason.REFUSED);
            return;
        }
        comeCooldown.markUsed(player.getUUID(), server.getTickCount());

        // Instant like a suggestion: he is set on his way, and the walk or teleport is the brain's job.
        npc.get().comeTo(player);
        status.succeededAtOnce(id);
    }

    /**
     * A player asked him to stop following. Only the player he follows can end the follow; it is instant, and he makes
     * his normal choice on the next tick. Server thread only.
     */
    public void stopFollowing(StopFollowingAction action) {
        String id = action.requestId();
        Optional<MachiavillagerEntity> npc = MachiavillagerLookup.find(server);
        if (npc.isEmpty()) {
            status.rejected(id, Reason.NPC_UNAVAILABLE);
            return;
        }
        if (server.getPlayerList().getPlayer(action.player()) == null) {
            status.rejected(id, Reason.PLAYER_OFFLINE);
            return;
        }
        StopAnswer answer = StopAnswer.decide(npc.get().followedPlayer(), action.player());
        if (answer != StopAnswer.STOPS) {
            status.rejected(id, answer == StopAnswer.NOT_FOLLOWING ? Reason.NOT_FOLLOWING : Reason.REFUSED);
            return;
        }

        npc.get().stopFollowing();
        status.succeededAtOnce(id);
    }

    /**
     * The backend asks him to play one sound at his position. The name is checked first, then the one cooldown for
     * every sound; the cooldown starts only when the sound really plays. Server thread only.
     */
    public void playSound(PlaySoundAction action) {
        String id = action.requestId();
        Optional<MachiavillagerEntity> npc = MachiavillagerLookup.find(server);
        if (npc.isEmpty()) {
            status.rejected(id, Reason.NPC_UNAVAILABLE);
            return;
        }
        Optional<NpcSound> sound = NpcSound.fromWire(action.sound());
        if (sound.isEmpty()) {
            status.rejected(id, Reason.INVALID_SOUND);
            return;
        }
        if (!soundCooldown.tryUse(server.getTickCount())) {
            status.rejected(id, Reason.RATE_LIMITED);
            return;
        }

        // A null source means every player near him hears it, not just one.
        MachiavillagerEntity body = npc.get();
        body.level().playSound(null, body.getX(), body.getY(), body.getZ(), soundEvent(sound.get()),
                SoundSource.NEUTRAL, 1.0F, 1.0F);
        Machiavillager.LOGGER.info("play_sound {}", Wire.name(sound.get()));
        status.succeededAtOnce(id);
    }

    // The vanilla sound for each allowed name. A switch, so a new NpcSound fails to compile until it has one.
    private static SoundEvent soundEvent(NpcSound sound) {
        return switch (sound) {
            case VILLAGER_YES -> SoundEvents.VILLAGER_YES;
            case VILLAGER_NO -> SoundEvents.VILLAGER_NO;
            case VILLAGER_CELEBRATE -> SoundEvents.VILLAGER_CELEBRATE;
            case BELL -> SoundEvents.BELL_RESONATE;
            case THUNDER -> SoundEvents.LIGHTNING_BOLT_THUNDER;
        };
    }

    /**
     * The backend asks what he can see. Answered at once from his position, with the facts in the succeeded status.
     * Rate limited first, so a refused query costs nothing. Server thread only.
     */
    public void query(QueryAction action) {
        String id = action.requestId();
        // Looked up before the window is used, so a query with no Machiavillager does not burn the next one's slot.
        Optional<MachiavillagerEntity> npc = MachiavillagerLookup.find(server);
        if (npc.isEmpty() || !(npc.get().level() instanceof ServerLevel level)) {
            status.rejected(id, Reason.NO_NPC);
            return;
        }
        if (!queryCooldown.tryUse(server.getTickCount())) {
            status.rejected(id, Reason.RATE_LIMITED);
            return;
        }
        status.accepted(id);
        List<String> facts;
        try {
            facts = perception.answer(new Scene(level, npc.get().blockPosition(), npc.get().knownVillage()),
                    action.queries());
        } catch (RuntimeException | LinkageError failure) {
            // Only the type is logged, so a bad API name shows up without any query text in the log.
            Machiavillager.LOGGER.warn("query {} failed: {}", id, failure.getClass().getSimpleName());
            status.failed(id, Reason.QUERY_FAILED);
            return;
        }
        status.succeeded(id, facts);
    }

    /** True while his come cooldown for this player runs: he went to them less than 30 seconds ago. */
    public boolean cameRecently(UUID player) {
        return !comeCooldown.isReady(player, server.getTickCount());
    }

    /** Called at the end of every server tick: says the next line when its turn comes, or ends the speech. */
    public void tick() {
        speech.tick();
    }

    /**
     * A normal chat message from a player. Within hearing range it cuts normal speech after the current line.
     * Commands never reach here; BridgeLifecycle filters them out. Private speech is never cut short.
     */
    public void onPlayerChat(ServerPlayer sender) {
        speech.onPlayerChat(sender);
    }

    // The band a batch is filed under. A kind with a band must name one; a kind without one must not name any.
    private static Optional<AffinityBand> bandFor(LineKind kind, String wire) {
        if (kind.usesBand() != (wire != null)) {
            return Optional.empty();
        }
        return wire == null ? Optional.of(AffinityBand.NONE) : AffinityBand.fromWire(wire);
    }

    // The situation a batch is filed under. Only a kind that uses one may name one; an absent one is the plain pool.
    private static Optional<LineSituation> situationFor(LineKind kind, String wire) {
        if (wire == null) {
            return Optional.of(LineSituation.NONE);
        }
        return kind.usesSituation() ? LineSituation.fromWire(wire) : Optional.empty();
    }
}
