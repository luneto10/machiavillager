package io.github.luneto10.machiavillager.domain.behavior;

/**
 * How far his voice carries, in blocks. Every "can this player hear him" check uses this one value, so
 * deciding to talk and actually being heard never disagree.
 */
public final class Hearing {
    public static final double DISTANCE = 24.0;

    /** {@link #DISTANCE} squared, for the {@code distanceToSqr} checks that skip the square root. */
    public static final double DISTANCE_SQR = DISTANCE * DISTANCE;

    /** How close a player must be to overhear him muttering to himself. */
    public static final double WHISPER_DISTANCE = 8.0;

    /** {@link #WHISPER_DISTANCE} squared, for the same square-root-free checks. */
    public static final double WHISPER_DISTANCE_SQR = WHISPER_DISTANCE * WHISPER_DISTANCE;

    private Hearing() {}
}
