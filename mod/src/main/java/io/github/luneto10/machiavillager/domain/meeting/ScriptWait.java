package io.github.luneto10.machiavillager.domain.meeting;

/** Decides when a summoned meeting pulls the player: at the end of the warning, or a little later for its talk. Pure. */
public final class ScriptWait {
    private ScriptWait() {}

    /**
     * True when the meeting should pull the player now. Never before the warning is over. After it, a meeting that
     * asked for a talk waits for the script, but only for {@link MeetingRules#SCRIPT_EXTRA_WAIT_TICKS} past the warning.
     * {@code extraTicks} is the time already spent past the warning.
     */
    public static boolean shouldPull(
            int ticksInWarning, int warningTicks, boolean requested, boolean scriptStored, int extraTicks) {
        // The player always gets the full countdown, whatever the talk does.
        if (ticksInWarning < warningTicks) {
            return false;
        }
        // No talk was asked for (bridge down): there is nothing to wait for.
        if (!requested) {
            return true;
        }
        // The script is here: pull at once, with no extra delay.
        if (scriptStored) {
            return true;
        }
        // The extra budget is spent: pull anyway, and the fallback ladder speaks.
        return extraTicks >= MeetingRules.SCRIPT_EXTRA_WAIT_TICKS;
    }
}
