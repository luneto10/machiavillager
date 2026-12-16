package io.github.luneto10.machiavillager.domain.meeting;

/** Rules that shape one summoned meeting. Constants only, so the tuning lives in one place. */
public final class MeetingRules {
    /** Safety cap: a meeting never lasts longer than 2 minutes and 30 seconds (talk, the question wait and the reply wait). */
    public static final int MAX_MEETING_TICKS = 3_000;

    /** Walking farther than this from him ends the meeting early, in blocks. */
    public static final double LEAVE_DISTANCE = 16.0;

    /** Affinity lost when the player walks off in the middle of the meeting. */
    public static final int RUDE_EXIT_AFFINITY_LOSS = 5;

    /** The warning before the meeting ends: 3 seconds. */
    public static final int WARNING_TICKS = 60;

    /** Extra wait past the warning for a talk still on its way: 8 seconds. Then he pulls the player anyway. */
    public static final int SCRIPT_EXTRA_WAIT_TICKS = 160;

    /** Minimum wait before he can summon the same player again after a real meeting: 10 minutes. */
    public static final int SUMMON_COOLDOWN_TICKS = 12_000;

    /** Delay before a blocked or cancelled summons is retried: 5 minutes. */
    public static final int SUMMON_RETRY_TICKS = 6_000;

    private MeetingRules() {}
}
