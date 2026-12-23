package io.github.luneto10.machiavillager.minecraft.behavior;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.SummonBlocker;
import io.github.luneto10.machiavillager.domain.meeting.MeetingRules;
import io.github.luneto10.machiavillager.domain.meeting.RetrySchedule;
import io.github.luneto10.machiavillager.domain.time.PerPlayerCooldown;
import io.github.luneto10.machiavillager.minecraft.informant.Suspicion;
import io.github.luneto10.machiavillager.minecraft.meeting.Meeting;
import io.github.luneto10.machiavillager.minecraft.meeting.MeetingContext;
import io.github.luneto10.machiavillager.minecraft.meeting.SummonFacts;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import io.github.luneto10.machiavillager.minecraft.world.Players;
import io.github.luneto10.machiavillager.minecraft.world.VillageFinder;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;

/**
 * Owns the summons of one brain: the running meeting (one at a time), the cooldown after a real one and the retry
 * timer of a refused one. The brain asks it; it never decides on its own. Server side only.
 */
final class SummonCoordinator {
    // The brain's village search, shared with the hints so both see the same last village.
    private final VillageFinder villages;
    // Read when a meeting starts; the brain owns the mood.
    private final Supplier<Mood> mood;
    // A reply may change his mood: the brain takes the change here, once.
    private final Consumer<Mood> moodChanged;
    private Meeting meeting;
    // Long cooldown, marked only when a meeting really pulled the player: the same player is not pulled again soon.
    private final PerPlayerCooldown cooldown = new PerPlayerCooldown(MeetingRules.SUMMON_COOLDOWN_TICKS);
    // Blocked or cancelled summons: each player is retried by timer, not by the dice.
    private final RetrySchedule retries = new RetrySchedule();

    SummonCoordinator(VillageFinder villages, Supplier<Mood> mood, Consumer<Mood> moodChanged) {
        this.villages = villages;
        this.mood = mood;
        this.moodChanged = moodChanged;
    }

    /** True while a meeting is running, from the warning to the walk home. */
    boolean active() {
        return meeting != null;
    }

    /** The player he is talking to right now, or null when no meeting is talking. Read by the meeting goal. */
    ServerPlayer partner(ServerLevel level) {
        if (meeting == null || !meeting.inMeeting()) {
            return null;
        }
        return Players.online(level, meeting.target());
    }

    /** The name of the player in the running meeting, or null when none runs. Shown by the dev bars. */
    String partnerName(ServerLevel level) {
        return meeting == null ? null : Players.nameOf(level, meeting.target());
    }

    /** Checked while the odds are built, so they only ever offer summons that may really happen. */
    boolean mayOffer(PathfinderMob npc, StoryData data, ServerPlayer player, long now) {
        return meeting == null
                && SummonFacts.check(npc, player, data.isOptedOut(player.getUUID()),
                        ready(player.getUUID(), now)).allowed();
    }

    private boolean ready(UUID player, long now) {
        return cooldown.isReady(player, now) && !retries.isPending(player);
    }

    /** Removed mid-meeting: the player is sent back now, so nobody is stranded away from home. */
    void abort(ServerLevel level) {
        if (meeting != null) {
            meeting.abort(level);
            meeting = null;
        }
    }

    /** Starts a meeting when none is running and the rules allow it. A refused summons is logged and retried soon. */
    void start(PathfinderMob npc, ServerLevel level, UUID target) {
        // One meeting at a time: a second summons waits for the first to end.
        if (meeting != null) {
            return;
        }

        // Offline players cannot be told anything, so the refusal is only logged.
        ServerPlayer player = Players.online(level, target);
        if (player == null) {
            Machiavillager.LOGGER.info("Summon blocked for {}: player offline", target);
            return;
        }

        // Fairness first: the opt-out and danger rules decide (the cooldown was already rolled in the dice).
        // A refused summons names its rule in the log only: the player is not told.
        Optional<SummonBlocker> blocker = refusalFor(npc, player, StoryData.get(level.getServer()));
        if (blocker.isPresent()) {
            refuse(target, blocker.get(), level.getGameTime());
            return;
        }

        // The cooldown is marked when the meeting ends, depending on whether he really pulled the player.
        meeting = Meeting.start(target, mood.get());
        Machiavillager.LOGGER.info("Machiavillager summons {}", Players.nameOf(level, target));
    }

    /** Advances the running meeting one tick, and forgets it once it has ended. Call only while {@link #active()}. */
    void tick(PathfinderMob npc, ServerLevel level) {
        UUID target = meeting.target();
        StoryData data = StoryData.get(level.getServer());
        // Re-checked during the warning; the cooldown is passed as ready, since this summons already spent it.
        Supplier<Optional<SummonBlocker>> recheck = () -> blocker(npc, level, target);
        meeting.takeMoodChange().ifPresent(moodChanged);
        if (!meeting.tick(new MeetingContext(npc, level, data, villages, recheck))) {
            markEnded(data, target, meeting.pulled(), level.getGameTime());
            meeting = null;
        }
    }

    // A meeting that pulled the player waits the long cooldown; one called off before the pull is retried by timer.
    private void markEnded(StoryData data, UUID target, boolean pulled, long now) {
        // A real meeting is rare, so it gets the long cooldown and any retry is done with.
        if (pulled) {
            cooldown.markUsed(target, now);
            retries.clear(target);
            return;
        }
        // Called off before the pull: retried later, unless he was told no.
        if (data.isOptedOut(target)) {
            retries.clear(target);
            return;
        }
        retries.schedule(target, now);
    }

    // Logs a refused summons and arranges its retry. Silent toward the player: the reason stays in the log.
    private void refuse(UUID target, SummonBlocker blocker, long now) {
        // Never chase a player who said no: opted out means no retry at all.
        if (blocker == SummonBlocker.OPTED_OUT) {
            Machiavillager.LOGGER.info("Summon blocked for {}: {}", target, blocker);
            retries.clear(target);
            return;
        }
        Machiavillager.LOGGER.info("Summon blocked for {}: {} (retry scheduled)", target, blocker);
        retries.schedule(target, now);
    }

    /**
     * Runs the summons whose retry timer has come due. A retry waits while a meeting runs or the player is
     * offline, and is armed for another full interval.
     */
    void retryDue(PathfinderMob npc, ServerLevel level) {
        long now = level.getGameTime();
        for (UUID player : retries.takeDue(now)) {
            // One meeting at a time, and an offline player cannot be pulled: wait one more interval.
            if (meeting != null || Players.online(level, player) == null) {
                retries.schedule(player, now);
                continue;
            }
            Machiavillager.LOGGER.info("Retrying summon of {}", Players.nameOf(level, player));
            start(npc, level, player);
        }
    }

    /** Calls in a traitor who has not been told yet, as soon as the rules of a summons allow it. */
    void verdictDue(PathfinderMob npc, ServerLevel level) {
        for (UUID player : Suspicion.unsentenced(level.getServer())) {
            if (meeting != null) {
                return;
            }
            // The cooldown between summonses does not hold a verdict back; danger and the other rules do.
            if (Players.online(level, player) == null || blocker(npc, level, player).isPresent()) {
                continue;
            }
            meeting = Meeting.verdict(player, mood.get());
            Machiavillager.LOGGER.info("Machiavillager summons a traitor {}", player);
        }
    }

    // Looked up each time it is asked: the player may have logged out since the last check.
    private Optional<SummonBlocker> blocker(PathfinderMob npc, ServerLevel level, UUID target) {
        ServerPlayer player = Players.online(level, target);
        // Offline: nothing to refuse here, since the meeting ends on its own once the player is gone.
        if (player == null) {
            return Optional.empty();
        }
        return refusalFor(npc, player, StoryData.get(level.getServer()));
    }

    private static Optional<SummonBlocker> refusalFor(PathfinderMob npc, ServerPlayer player, StoryData data) {
        return SummonFacts.check(npc, player, data.isOptedOut(player.getUUID()), true).blocker();
    }
}
