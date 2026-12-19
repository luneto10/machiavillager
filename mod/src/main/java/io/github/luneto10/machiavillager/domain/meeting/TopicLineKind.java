package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.lines.LineKind;

import java.util.Optional;

/** Which pooled line kind speaks each agenda topic of a summoned meeting. Pure: no world access. */
public final class TopicLineKind {

    private TopicLineKind() {}

    /**
     * The pooled line kind for the topic, or empty when the topic has no pool (the question): its fixed text speaks.
     * Exhaustive: a new topic must say which kind it uses, or none, before this compiles.
     */
    public static Optional<LineKind> of(Topic topic) {
        return switch (topic) {
            case OPENING -> Optional.of(LineKind.MEETING_OPENING);
            case STATUS -> Optional.of(LineKind.MEETING_STATUS);
            case VILLAGE -> Optional.of(LineKind.MEETING_VILLAGE);
            case BOND -> Optional.of(LineKind.MEETING_BOND);
            case INDEPENDENCE -> Optional.of(LineKind.MEETING_INDEPENDENCE);
            // No pool for gossip or the question: their fixed text speaks.
            case GOSSIP -> Optional.empty();
            case DEBT -> Optional.empty();
            case REQUEST -> Optional.empty();
            case QUESTION -> Optional.empty();
            // The format parts are written by the backend; their fixed text is only the fallback.
            case CONFESSION, ANECDOTE, GLOAT, INTERROGATION, DECREE, BARGAIN -> Optional.empty();
            case CLOSING -> Optional.of(LineKind.MEETING_CLOSING);
        };
    }
}
