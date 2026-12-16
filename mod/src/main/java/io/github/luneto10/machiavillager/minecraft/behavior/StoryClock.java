package io.github.luneto10.machiavillager.minecraft.behavior;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.behavior.IndependenceDrift;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.time.Countdown;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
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
    // Independence also drifts with time: alone it rises, in company it falls.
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
        driftIndependence(level, playersNear);

        // Nobody close enough to watch him: the story waits.
        if (!playersNear) {
            return;
        }

        // The hint clock counts the same active time as the story clock.
        activeTicksSinceHint += STORY_CLOCK_TICKS;

        // Remember the phase before growing, so a change can be logged.
        StoryData data = StoryData.get(level.getServer());
        Phase before = data.progress().phase();
        data.setProgress(data.progress().grow(STORY_CLOCK_TICKS, StoryData.personality(level.getServer())));
        Phase after = data.progress().phase();

        // Logged only on a real change, so the log stays quiet otherwise.
        if (before != after) {
            Machiavillager.LOGGER.info("Machiavillager phase: {} -> {}", before, after);
        }
    }

    /** Moves independence by the drift's whole points, if any. Saved only when the value really changes. */
    private void driftIndependence(ServerLevel level, boolean playersNear) {
        int delta = drift.tick(STORY_CLOCK_TICKS, playersNear);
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
