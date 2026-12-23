package io.github.luneto10.machiavillager.minecraft.behavior;

import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.application.ChooseNextAction;
import io.github.luneto10.machiavillager.domain.WeightedDice;
import io.github.luneto10.machiavillager.domain.behavior.BarkGate;
import io.github.luneto10.machiavillager.domain.behavior.GiftRule;
import io.github.luneto10.machiavillager.domain.behavior.HitReaction;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.MoodDrift;
import io.github.luneto10.machiavillager.domain.behavior.NpcAction;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.behavior.Situation;
import io.github.luneto10.machiavillager.domain.behavior.TeleportPolicy;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.lines.AffinityBand;
import io.github.luneto10.machiavillager.domain.lines.GiftLines;
import io.github.luneto10.machiavillager.domain.lines.LineKind;
import io.github.luneto10.machiavillager.domain.lines.LineSituation;
import io.github.luneto10.machiavillager.domain.lines.LineRules;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.PlanRules;
import io.github.luneto10.machiavillager.domain.time.Countdown;
import io.github.luneto10.machiavillager.domain.time.PerPlayerCooldown;
import io.github.luneto10.machiavillager.domain.ledger.PlayerLedger;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.story.PlayerLedgers;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import io.github.luneto10.machiavillager.minecraft.npc.SafeTeleport;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import io.github.luneto10.machiavillager.minecraft.world.Players;
import io.github.luneto10.machiavillager.minecraft.world.VillageFinder;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;

/**
 * The NPC's decision maker. Asks the decision engine what to do every 10-30 seconds, then carries
 * out the part that touches the body. Server side only.
 */
public final class NpcBrain {
    private static final int MIN_DECISION_TICKS = 200; // 10 s
    private static final int MAX_DECISION_TICKS = 600; // 30 s
    private static final long CATCH_UP_COOLDOWN_TICKS = 100; // 5 s between teleports to the same player
    private static final int PERCENT = 100;

    private final ChooseNextAction chooser = ChooseNextAction.withDefaultCatalog();
    private NpcAction current = new NpcAction.Wander();
    // The brain runs on the single server thread, so caching the thread-local generator in a field is safe.
    private final Countdown decisionTimer = Countdown.randomBetween(
            MIN_DECISION_TICKS, MAX_DECISION_TICKS, ThreadLocalRandom.current());
    private final StoryClock storyClock = new StoryClock();
    private final MoodDrift moodDrift = new MoodDrift();
    // How long a stop request keeps him from choosing to follow again: 2 minutes.
    private static final long FOLLOW_PAUSE_TICKS = 2_400;
    private final PerPlayerCooldown catchUpCooldown = new PerPlayerCooldown(CATCH_UP_COOLDOWN_TICKS);
    // Rate limits hits, so punching him cannot farm independence.
    private final HitReaction hitReaction = new HitReaction();
    // After a player tells him to stop following, no new follow is chosen before this game time (ticks).
    private long followPausedUntil;
    private final BrainDebugOverlay overlay = new BrainDebugOverlay();
    // Holds unprompted speech after damage or combat, with one deferred line. Forced dev actions skip it.
    private final BarkGate<Runnable> barkGate = new BarkGate<>();
    private final VillageFinder villages = new VillageFinder();
    // True while a bridge speech is running; the brain then makes no new decision, so no bark talks over it.
    private final BooleanSupplier speaking;
    // The meeting, its cooldown and its retries. It reads and changes the mood through the brain.
    private final SummonCoordinator summons = new SummonCoordinator(villages, () -> mood(), this::setMood);

    /**
     * Speaking is supplied by the caller: the brain only asks, so it does not know about the bridge.
     */
    public NpcBrain(BooleanSupplier speaking) {
        this.speaking = Objects.requireNonNull(speaking, "speaking");
    }

    /**
     * The village he already knows: the plan's target first, then the last one he found. Never starts a search, so it
     * is cheap enough for a query on the server thread.
     */
    public Optional<BlockPos> knownVillage(MinecraftServer server) {
        return StoryData.get(server).plan()
                .flatMap(Plan::target)
                .map(target -> new BlockPos(target.x(), 0, target.z()))
                .or(villages::lastKnown);
    }

    /** True while a meeting is running, from the warning to the walk home. */
    public boolean inMeeting() {
        return summons.active();
    }

    /** Called every server tick. Decides again when the timer runs out, then acts on the decision. */
    public void tick(PathfinderMob npc, ServerLevel level) {
        long now = level.getGameTime();
        // A meeting is attention: he cannot get bored in the middle of one.
        if (summons.active()) {
            moodDrift.contact(now);
        }
        moodDrift.tick(now);
        // A mob or player still counts as hitting him while vanilla keeps its last-hurt record.
        if (npc.getLastHurtByMob() != null || npc.getLastHurtByPlayer() != null) {
            barkGate.markQuiet(now);
        }

        // A meeting owns him: decisions wait until it ends, while the story clock keeps running.
        if (summons.active()) {
            summons.tick(npc, level);
        } else if (decisionTimer.tick() && !speaking.getAsBoolean()) {
            decide(npc, level);
        }

        // A held line goes out once the quiet window ends, never over a bridge speech or inside a meeting.
        if (!speaking.getAsBoolean() && !summons.active()) {
            barkGate.release(now).ifPresent(deferred -> deferred.speech().run());
        }
        if (storyClock.tick()) {
            // Before the presence check: a retry is due whether or not anyone is near.
            summons.retryDue(npc, level);
            summons.verdictDue(npc, level);
            storyClock.grow(npc, level);
        }

        // Suppliers: nothing is read or built unless the overlay really shows (dev, every 10 ticks).
        overlay.show(
                npc,
                level,
                () -> describe(current, level),
                mood(),
                decisionTimer.remainingTicks(),
                MAX_DECISION_TICKS,
                () -> story(level),
                () -> summons.partnerName(level),
                BridgeLifecycle::aiLineText);
    }

    /** Called when he is removed from the world (dead, or his chunk unloaded): his dev bars go with him. */
    public void onRemoved() {
        overlay.hideAll();
        barkGate.clear();
    }

    /** Removed mid-meeting: the player is sent back now, so nobody is stranded away from home. */
    public void abortMeeting(ServerLevel level) {
        summons.abort(level);
    }

    /**
     * Being hit lowers his affinity for the attacker and raises his independence, within rate limits. He answers
     * every hit with a hurt line, whether or not the affinity dropped, at most once per speech cooldown per attacker.
     * The band is read after the hit is applied. A pool with no line yet is waited for, not skipped.
     */
    public void onHurtBy(PathfinderMob npc, ServerLevel level, Player attacker) {
        UUID attackerId = attacker.getUUID();
        long now = level.getGameTime();
        barkGate.markQuiet(now);
        // Asked before the hit is applied, so the speech cooldown is its own and never depends on the affinity loss.
        boolean mayReact = hitReaction.mayReact(attackerId, now);
        StoryData data = story(level);
        data.setRelationships(hitReaction.apply(data.relationships(), attackerId, now));
        Relationships after = data.relationships();
        int affinityAfter = after.affinityOf(attackerId);
        Machiavillager.LOGGER.info(
                "Machiavillager was hit by {}: affinity {}, independence {}",
                attackerId,
                affinityAfter,
                after.independence());
        if (mayReact) {
            sayHurt(npc, level, attacker, affinityAfter);
            // Only a real player is reported; the rate limit above keeps a flood of hits from reaching the backend.
            if (attacker instanceof ServerPlayer player) {
                BridgeLifecycle.reportGameEvent(player, GameEventKind.HIT);
            }
        }
    }

    /**
     * A player offers him a pumpkin pie. The gift rule decides: an accepted pie raises the affinity and starts the
     * hour, a refused one changes nothing. Returns whether the pie was taken, so the caller consumes it only then.
     */
    public boolean receiveGift(PathfinderMob npc, ServerLevel level, Player player) {
        UUID playerId = player.getUUID();
        long now = level.getGameTime();
        StoryData data = story(level);
        int before = data.relationships().affinityOf(playerId);
        GiftRule.GiftOutcome outcome = GiftRule.give(before, data.lastGiftTick(playerId), now);
        if (outcome.accepted()) {
            data.setRelationships(data.relationships().withAffinity(playerId, outcome.affinity()));
            data.recordGift(playerId, now);
            PlayerLedgers.count(level.getServer(), playerId, PlayerLedger::withGift);
            if (player instanceof ServerPlayer serverPlayer) {
                BridgeLifecycle.reportGameEvent(serverPlayer, GameEventKind.GAVE_GIFT);
            }
            NpcSpeech.say(npc, GiftLines.accepted(before, ThreadLocalRandom.current()));
        } else {
            NpcSpeech.say(npc, GiftLines.refused(ThreadLocalRandom.current()));
        }
        Machiavillager.LOGGER.info(
                "Machiavillager gift {}: affinity {}", outcome.accepted() ? "accepted" : "refused", outcome.affinity());
        return outcome.accepted();
    }

    // A scripted reaction: an empty pool waits for its batch; the waiter drops out silently if he is gone by then.
    private void sayHurt(PathfinderMob npc, ServerLevel level, Player attacker, int affinity) {
        String name = attacker.getName().getString();
        BridgeLifecycle.lines().ifPresent(lines -> lines.takeScriptedOrWait(
                LineKind.HURT, currentPhase(level), mood(), AffinityBand.of(affinity), template -> {
                    // Checked again here: the batch may arrive after he died or was removed.
                    if (npc.isAlive() && !npc.isRemoved()) {
                        NpcSpeech.say(npc, LineRules.fill(template, name, 0, 0));
                    }
                }));
    }

    /** The scripted catch-up line for this player, in his band of the affinity. Empty while the pool is not ready. */
    public Optional<String> catchUpLine(ServerLevel level, Player player) {
        int affinity = story(level).relationships().affinityOf(player.getUUID());
        return scriptedLine(level, LineKind.TELEPORT, AffinityBand.of(affinity), true);
    }

    private void decide(PathfinderMob npc, ServerLevel level) {
        current = chooser.choose(snapshot(npc, level), ThreadLocalRandom.current());

        // He was told to stop: a follow is not chosen again until the pause ends, so the stop does not look ignored.
        if (current instanceof NpcAction.Follow && level.getGameTime() < followPausedUntil) {
            current = new NpcAction.Wander();
        }
        Machiavillager.LOGGER.info("Machiavillager decided: {}", describe(current, level));
        act(npc, level, false);
    }

    /** Dev: the odds of his next decision, most likely first, e.g. "Follow(Player388) 53% | Wander 26%". */
    public String describeOdds(PathfinderMob npc, ServerLevel level) {
        // The same snapshot decide() uses, so the odds shown are the odds he would really roll.
        WeightedDice<NpcAction> odds = chooser.odds(snapshot(npc, level));

        return odds.outcomes().stream()
                .sorted(Comparator.<NpcAction>comparingDouble(odds::chanceOf).reversed())
                .map(action -> describe(action, level) + " " + Math.round(odds.chanceOf(action) * PERCENT) + "%")
                .collect(Collectors.joining(" | "));
    }

    /** The world as he sees it right now: the input to every decision. */
    private Situation snapshot(PathfinderMob npc, ServerLevel level) {
        // One story read per snapshot; the summons check needs the opt-outs from the same story.
        StoryData data = story(level);
        Phase phase = data.progress().phase();
        long now = level.getGameTime();
        return SituationSnapshot.take(npc, level, mood(), phase, storyClock.activeTicksSinceHint(), data.relationships(),
                player -> summons.mayOffer(npc, data, player, now),
                id -> data.standingOf(id) == Faction.RESISTANCE);
    }

    /**
     * Dev only: makes the action the current decision and acts on it now. It skips the dice, the phase
     * and the cooldowns on purpose, so any action can be tested on demand.
     */
    public void forceAction(PathfinderMob npc, ServerLevel level, NpcAction action) {
        current = action;
        Machiavillager.LOGGER.info("Machiavillager forced: {}", describe(current, level));

        // Restart the timer so the forced action lasts a full decision interval, not the rest of the old one.
        decisionTimer.restart();

        // Act right away instead of waiting for the next tick; forced, so it skips the speech cap.
        act(npc, level, true);
    }

    /**
     * A player called him and the come rule said yes: he follows that player for a full decision interval. His
     * chunk may be loaded but not ticking, so the follow goal might never run; the dog teleport is tried at once.
     */
    public void comeTo(PathfinderMob npc, ServerLevel level, ServerPlayer player) {
        current = new NpcAction.Follow(player.getUUID());
        followPausedUntil = 0;
        decisionTimer.restart();
        Machiavillager.LOGGER.info("Machiavillager comes to {}", player.getPlainTextName());

        // Same rules as the follow goal's catch-up: far, same dimension, he cares, and its own cooldown.
        if (tryStartCatchUp(player, npc)) {
            SafeTeleport.tryTeleportNear(npc, player);
        }
    }

    /** The player he follows, or empty when his current decision is not a follow. Server thread only. */
    public Optional<UUID> followedPlayer() {
        return current instanceof NpcAction.Follow follow ? Optional.of(follow.target()) : Optional.empty();
    }

    /** Ends the follow: his decision goes back to the normal choice, which wanders until the next decision. */
    public void stopFollowing(ServerLevel level) {
        current = new NpcAction.Wander();
        followPausedUntil = level.getGameTime() + FOLLOW_PAUSE_TICKS;
        Machiavillager.LOGGER.info("Machiavillager stops following on request");
    }

    /** Someone paid attention to him. Server thread only. */
    public void noticed(long now) {
        moodDrift.contact(now);
    }

    /** Someone hit or offended him. Server thread only. */
    public void offended(long now) {
        moodDrift.offended(now);
    }

    /** His current temperament. Server thread only. */
    public Mood mood() {
        return moodDrift.mood();
    }

    /** Dev: changes his mood now. The next decision already uses it. */
    public void setMood(Mood mood) {
        moodDrift.set(mood);
    }

    /** Dev: makes the brain decide again on the next tick. */
    public void decideNow() {
        decisionTimer.expireNow();
    }

    /** The player the NPC should walk after, or null when the current decision is not a follow. */
    public Player followTarget(ServerLevel level) {
        return current instanceof NpcAction.Follow follow ? level.getPlayerByUUID(follow.target()) : null;
    }

    /**
     * True when the follow goal may teleport next to this player now (dog-style catch-up). Side effect: when it
     * returns true, the catch-up cooldown for this player starts, so ask only when about to teleport.
     */
    public boolean tryStartCatchUp(Player player, PathfinderMob npc) {
        if (!(current instanceof NpcAction.Follow follow) || !follow.target().equals(player.getUUID())) {
            return false;
        }
        if (player.isSpectator() || player.isPassenger() || player.isFallFlying()) {
            return false;
        }

        // Cooldown first: a teleport to the same friend is not repeated right away.
        long now = npc.level().getGameTime();
        if (!catchUpCooldown.isReady(player.getUUID(), now)) {
            return false;
        }

        boolean allowed = TeleportPolicy.mayCatchUp(
                mood(),
                npc.distanceTo(player),
                npc.level() == player.level(),
                story((ServerLevel) npc.level()).relationships().caresAbout(player.getUUID()));

        if (allowed) {
            catchUpCooldown.markUsed(player.getUUID(), now);
        }
        return allowed;
    }

    private void act(PathfinderMob npc, ServerLevel level, boolean forced) {
        // Sealed interface + exhaustive switch: adding a new NpcAction makes this fail to compile until it is handled.
        switch (current) {
            case NpcAction.Follow _ -> {
                // Nothing to do here: the FollowPlayerGoal reads followTarget().
            }
            case NpcAction.Wander _ -> {
                // Nothing to do here: the vanilla stroll goal runs whenever MOVE is free.
            }
            case NpcAction.Bark bark -> speakUnprompted(
                    npc, level, LineKind.BARK, forced, () -> bark(npc, level, bark.listener(), forced));
            case NpcAction.Hint hint -> speakUnprompted(
                    npc, level, LineKind.HINT, forced, () -> giveHint(npc, level, hint.listener(), forced));
            case NpcAction.Summon summon -> summons.start(npc, level, summon.target());
            case NpcAction.Mutter() -> speakUnprompted(
                    npc, level, LineKind.MUTTER, forced, () -> mutter(npc, level, forced));
        }
    }

    // Speaks an unprompted line now, or holds it in the gate during a quiet window. Forced dev actions never wait.
    private void speakUnprompted(PathfinderMob npc, ServerLevel level, LineKind kind, boolean forced, Runnable speak) {
        if (forced) {
            speak.run();
            return;
        }
        // A held line may run much later: it is dropped if he died or was removed in the meantime.
        Runnable guarded = () -> {
            if (npc.isAlive() && !npc.isRemoved()) {
                speak.run();
            }
        };
        BarkGate.Outcome outcome = barkGate.offer(kind, level.getGameTime(), guarded);
        if (outcome == BarkGate.Outcome.SPEAK_NOW) {
            speak.run();
        } else {
            Machiavillager.LOGGER.info(
                    "Machiavillager held {} line: {} (suppressed {})", kind, outcome, barkGate.suppressed());
        }
    }

    /** The player he is talking to right now, or null when no meeting is talking. Read by the meeting goal. */
    public Player meetingPartner(ServerLevel level) {
        return summons.partner(level);
    }

    /** Says one bark to the listener, taken from the line pools. Silent when the listener left or no line is ready. */
    private void bark(PathfinderMob npc, ServerLevel level, UUID listenerId, boolean forced) {
        Player listener = level.getPlayerByUUID(listenerId);
        if (listener == null) {
            return;
        }
        AffinityBand band = bandOf(level, listenerId);
        scriptedLine(level, LineKind.BARK, band, forced).ifPresent(template ->
                NpcSpeech.say(npc, LineRules.fill(template, listener.getPlainTextName(), 0, 0)));
    }

    private void giveHint(PathfinderMob npc, ServerLevel level, UUID listenerId, boolean forced) {
        // Reset first, also when nothing is found, so a failed search is not retried for 10 minutes.
        storyClock.resetHint();

        Player listener = level.getPlayerByUUID(listenerId);
        if (listener == null || BridgeLifecycle.lines().isEmpty()) {
            return;
        }

        Optional<BlockPos> village = villages.nearest(level, npc.blockPosition());
        if (village.isEmpty()) {
            Machiavillager.LOGGER.info("No village within reach, no hint.");
            return;
        }

        // The first village he finds becomes the plan's target; a target that is already set never changes.
        rememberPlanTarget(level, village.get());

        // Taken only once a village is known, so a line is never used up on a hint that cannot name one.
        scriptedLine(level, LineKind.HINT, bandOf(level, listenerId), forced).ifPresent(template -> {
            BlockPos at = village.get();
            NpcSpeech.say(npc, LineRules.fill(template, listener.getPlainTextName(), at.getX(), at.getZ()));
        });
    }

    private static void rememberPlanTarget(ServerLevel level, BlockPos at) {
        StoryData data = story(level);
        Plan plan = data.ensurePlan(StoryData.planSeed(level.getServer()));
        if (!PlanRules.hasTarget(plan)) {
            data.setPlan(PlanRules.withTarget(plan, at.getX(), at.getZ()));
        }
    }

    /** Mutters one line for the phase and the world around him. Only players within whisper range overhear it. */
    private void mutter(PathfinderMob npc, ServerLevel level, boolean forced) {
        StoryData data = story(level);
        LineSituation situation = LineSituationReader.read(npc, level, data);
        // A debtor or request line names the player it speaks to, so the nearest such player's name goes in.
        Optional<LineSituationReader.Named> named = LineSituationReader.named(npc, level, data, situation);
        Optional<String> situational = scriptedLine(level, LineKind.MUTTER, AffinityBand.NONE, situation, forced);
        if (situational.isPresent()) {
            String line = situational.get();
            String spoken = named.map(player -> LineRules.fill(line, player.name(), 0, 0)).orElse(line);
            NpcSpeech.whisper(npc, spoken);
            // A request line used up the news of that request: the mark clears only once the line is said.
            named.filter(LineSituationReader.Named::requestMark)
                    .ifPresent(player -> story(level).clearLastRequest(player.player()));
            // A player who came back is remarked on once: the mark clears only once the line is said.
            if (situation == LineSituation.RETURNED_NEAR) {
                named.ifPresent(player -> story(level).clearReturned(player.player()));
            }
            return;
        }

        // No line for this situation yet (its pool is being written): a plain mutter instead of silence, mark kept.
        if (situation != LineSituation.NONE) {
            scriptedLine(level, LineKind.MUTTER, AffinityBand.NONE, LineSituation.NONE, forced)
                    .ifPresent(line -> NpcSpeech.whisper(npc, line));
        }
    }

    private Optional<String> scriptedLine(ServerLevel level, LineKind kind, AffinityBand band, boolean forced) {
        return scriptedLine(level, kind, band, LineSituation.NONE, forced);
    }

    // One line from the pools for the current phase and mood; empty when the bridge is off, the cap refuses or no line is ready.
    private Optional<String> scriptedLine(
            ServerLevel level, LineKind kind, AffinityBand band, LineSituation situation, boolean forced) {
        return BridgeLifecycle.lines()
                .flatMap(lines -> lines.take(kind, currentPhase(level), mood(), band, situation, forced));
    }

    private static StoryData story(ServerLevel level) {
        return StoryData.get(level.getServer());
    }

    // The band of the player who will hear the line, so a bark or hint suits how he feels about them.
    private static AffinityBand bandOf(ServerLevel level, UUID listenerId) {
        return AffinityBand.of(story(level).relationships().affinityOf(listenerId));
    }

    private static Phase currentPhase(ServerLevel level) {
        return story(level).progress().phase();
    }

    private static String describe(NpcAction action, ServerLevel level) {
        return switch (action) {
            case NpcAction.Follow follow -> "Follow(" + Players.nameOf(level, follow.target()) + ")";
            case NpcAction.Wander() -> "Wander";
            case NpcAction.Bark bark -> "Bark(" + Players.nameOf(level, bark.listener()) + ")";
            case NpcAction.Hint hint -> "Hint(" + Players.nameOf(level, hint.listener()) + ")";
            case NpcAction.Summon summon -> "Summon(" + Players.nameOf(level, summon.target()) + ")";
            case NpcAction.Mutter() -> "Mutter";
        };
    }
}
