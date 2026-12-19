package io.github.luneto10.machiavillager.domain.meeting;

import java.util.List;
import java.util.Optional;

/**
 * The shape of one summoned meeting. A format swaps the plain status part for its own part, so two talks in a row do
 * not share the same middle. The wire name is the constant in lowercase.
 */
public enum MeetingFormat {
    /** The plain report: the status part stays. */
    BALANCE(Optional.empty()),
    /** A short odd story from his past. */
    ANECDOTE(Optional.of(Topic.ANECDOTE)),
    /** He brags about the empire. */
    GLOAT(Optional.of(Topic.GLOAT)),
    /** He questions the player like a suspicious ruler. */
    INTERROGATION(Optional.of(Topic.INTERROGATION)),
    /** The rare one: a piece of his secret story. */
    CONFESSION(Optional.of(Topic.CONFESSION));

    private final Optional<Topic> replacesStatus;

    MeetingFormat(Optional<Topic> replacesStatus) {
        this.replacesStatus = replacesStatus;
    }

    /** The agenda with this format's part in the place of the status part. */
    public List<Topic> shape(List<Topic> agenda) {
        return replacesStatus
                .map(part -> agenda.stream()
                        .map(topic -> topic == Topic.STATUS ? part : topic)
                        .toList())
                .orElse(agenda);
    }
}
