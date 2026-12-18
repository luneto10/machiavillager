package io.github.luneto10.machiavillager.domain.army;

/**
 * One speaker at a time: the army shares a single voice, so when a patrol meets a player only the first soldier to
 * ask speaks and the rest stay quiet until the pause is over. Pure: the caller gives the clock.
 */
public final class SharedVoice {
    private final long pauseTicks;
    private long freeAt;

    public SharedVoice(long pauseTicks) {
        this.pauseTicks = pauseTicks;
    }

    /** Takes the voice at this time when it is free, and returns whether the caller may speak now. */
    public synchronized boolean tryTake(long now) {
        if (now < freeAt) {
            return false;
        }
        freeAt = now + pauseTicks;
        return true;
    }
}
