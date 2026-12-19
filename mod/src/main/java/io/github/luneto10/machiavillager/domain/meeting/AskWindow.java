package io.github.luneto10.machiavillager.domain.meeting;

import java.util.List;

/**
 * The timing and the shape of the closing question of a summoned meeting. Pure: the tick logic asks these
 * questions and does not decide them itself.
 */
public final class AskWindow {
    /** How long he waits for the player to answer the question: 20 seconds. */
    public static final int ASK_WINDOW_TICKS = 400;

    /** How long he waits for the backend's reaction to the answer: 8 seconds. */
    public static final int REPLY_WAIT_TICKS = 160;

    /** How many free exchanges the player gets when the floor is open and no question was asked. */
    public static final int MAX_EXCHANGES = 10;

    private AskWindow() {}

    /** True when the topic right before the closing line is the question. */
    public static boolean endsWithQuestion(List<Topic> agenda) {
        // The closing line is always last, so the question sits one place before it.
        return agenda.size() >= 2 && agenda.get(agenda.size() - 2) == Topic.QUESTION;
    }

    /** True once a wait has run its full length. */
    public static boolean elapsed(int ticksWaited, int windowTicks) {
        return ticksWaited >= windowTicks;
    }
}
