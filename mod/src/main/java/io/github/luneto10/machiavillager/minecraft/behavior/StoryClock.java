package io.github.luneto10.machiavillager.minecraft.behavior;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.behavior.IndependenceDrift;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.time.Countdown;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import io.github.luneto10.machiavillager.minecraft.story.StorySpeed;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;

/**
 * The slow clock of one brain: once a second it moves his independence, and while someone is near it grows his
 * story and counts the time since his last hint. Server side only.
 */
final class StoryClock {
    private static final int STORY_CLOCK_TICKS = 20; // grows once per second
    private static final double PRESENCE_RADIUS = 32.0; // same radius he sees players in

    private final Countdown clock = Countdown.every(STORY_CLOCK_TICKS);
    private final IndependenceDrift drift = new IndependenceDrift();
    // In memory only: after a restart the first hint waits the minimum again.
    private long activeTicksSinceHint;

    /** Advances the clock one tick; true on the tick a full second has passed. */
    boolean tick() {
        return clock.tick();
    }

    /** How long players have been near him since his last hint, in ticks. */
    long activeTicksSinceHint() {
        return activeTicksSinceHint;
    }

    /** Starts the wait for the next hint over. Also called when a hint search found nothing. */
    void resetHint() {
        activeTicksSinceHint = 0;
    }

    /**
     * Independence drifts on every clock step, with or without company. Ambition grows only while players are near
     * him: an empty server never advances the story.
     */
    void grow(PathfinderMob npc, ServerLevel level) {
        // Time alone only counts while his chunk is loaded: he does not tick otherwise, see #57.
        boolean playersNear = level.getNearestPlayer(npc, PRESENCE_RADIUS) != null;
        // One clock step in story ticks: a dev speed stretches it, so a campaign can be tested in minutes.
        int step = STORY_CLOCK_TICKS * StorySpeed.get();
        driftIndependence(level, playersNear, step);

        if (!playersNear) {
            return;
        }

        activeTicksSinceHint += step;

        StoryData data = StoryData.get(level.getServer());
        Phase before = data.progress().phase();
        data.setProgress(data.progress().grow(step, StoryData.personality(level.getServer())));
        Phase after = data.progress().phase();

        if (before != after) {
            Machiavillager.LOGGER.info("Machiavillager phase: {} -> {}", before, after);
        }
    }

    /** Moves independence by the drift's whole points, if any. Saved only when the value really changes. */
    private void driftIndependence(ServerLevel level, boolean playersNear, int step) {
        int delta = drift.tick(step, playersNear);
        // Most clock steps earn no full point, so the log stays quiet.
        if (delta == 0) {
            return;
        }
        StoryData data = StoryData.get(level.getServer());
        int before = data.relationships().independence();
        data.setRelationships(data.relationships().withIndependence(before + delta));
        int after = data.relationships().independence();
        Machiavillager.LOGGER.info(
                "Machiavillager independence {} -> {} ({})", before, after, playersNear ? "company" : "alone");
    }
}
