package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.lines.LineKind;

/** Which pooled line kind speaks each agenda topic of a summoned meeting. Pure: no world access. */
public final class TopicLineKind {

    private TopicLineKind() {}

    /** The pooled line kind for the topic. Exhaustive: a new topic must name its kind before this compiles. */
    public static LineKind of(Topic topic) {
        return switch (topic) {
            case OPENING -> LineKind.MEETING_OPENING;
            case STATUS -> LineKind.MEETING_STATUS;
            case VILLAGE -> LineKind.MEETING_VILLAGE;
            case BOND -> LineKind.MEETING_BOND;
            case INDEPENDENCE -> LineKind.MEETING_INDEPENDENCE;
            case CLOSING -> LineKind.MEETING_CLOSING;
        };
    }
}
