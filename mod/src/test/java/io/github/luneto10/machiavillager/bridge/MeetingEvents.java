package io.github.luneto10.machiavillager.bridge;

import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.bridge.MeetingNeededEvent;
import io.github.luneto10.machiavillager.domain.bridge.MeetingReplyEvent;
import io.github.luneto10.machiavillager.domain.debt.DebtOwed;
import io.github.luneto10.machiavillager.domain.meeting.MeetingFormat;
import io.github.luneto10.machiavillager.domain.meeting.Topic;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.time.Instant;
import java.util.List;

/** Meeting events with the dull fields filled in, so a test names only what it checks. */
public final class MeetingEvents {
    private static final String EVENT_ID = "evt_01HZX8K2M9";
    private static final String MEETING_ID = "meet_01HZX8K2M9";

    private MeetingEvents() {}

    /** A talk with these topics and nothing else. */
    public static MeetingNeededEvent needed(List<Topic> topics) {
        return needed(topics, null, null, null, null, Stance.ALLY, false, MeetingFormat.BALANCE);
    }

    /** A talk with every optional part given; pass null where the test has none. */
    public static MeetingNeededEvent needed(
            List<Topic> topics,
            Plan.Target village,
            Scheme scheme,
            String gossipAbout,
            DebtOwed debt,
            Stance stance,
            boolean traitor,
            MeetingFormat format) {
        return new MeetingNeededEvent(EVENT_ID, Instant.EPOCH, MEETING_ID, "Ana", Phase.REGIME, Mood.CALM, 50, 40,
                stance, topics, village, scheme, gossipAbout, debt, null, null, null, null, null, traitor, format,
                null);
    }

    /** A reply with this text; the player id and the open floor are given when the test checks them. */
    public static MeetingReplyEvent reply(String text, boolean open, String playerUuid) {
        return new MeetingReplyEvent(EVENT_ID, Instant.EPOCH, MEETING_ID, "Ana", Phase.REGIME, Mood.CALM, 50, 40,
                Stance.ALLY, text, List.of("Sit."), null, open, playerUuid);
    }
}
