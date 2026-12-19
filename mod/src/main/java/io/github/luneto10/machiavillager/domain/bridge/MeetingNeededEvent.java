package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.debt.DebtOwed;
import io.github.luneto10.machiavillager.domain.debt.RequestAsk;
import io.github.luneto10.machiavillager.domain.debt.RequestNews;
import io.github.luneto10.machiavillager.domain.meeting.MeetingFormat;
import io.github.luneto10.machiavillager.domain.meeting.Topic;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * The mod summoned a player and asks the backend to write the whole talk. The backend answers with a
 * deliver_meeting action; no reply is required here.
 *
 * @param eventId the event id, prefixed evt_
 * @param occurredAt when the mod asked, in UTC
 * @param meetingId the id the mod chose; the backend echoes it back
 * @param playerName the summoned player's name
 * @param phase the story phase
 * @param mood his mood
 * @param affinity how much he likes the player, 0 to 100
 * @param independence how far he has broken away, 0 to 100
 * @param stance where the player stands on his plan
 * @param topics the parts of the talk, in order: 2 to 8, starts with opening, ends with closing, no repeats;
 *     the question, when present, is second to last
 * @param village the village he points out, required exactly when the topics name it; null otherwise
 * @param scheme the scheme of his plan; required when the topics ask the question, null when unknown
 * @param gossipAbout the player he talks badly about, required exactly when the topics name gossip; null otherwise
 * @param debt what the player still owes him, required exactly when the topics name debt; null otherwise
 * @param request the new request, required exactly when the topics name request; null otherwise
 * @param lastRequest the news of the player's last request, when one ended since the last meeting; null otherwise
 * @param ledger what he has counted about the player; null when he has no ledger of them
 * @param side the side the player stands on in the empire; null when unknown
 * @param ruler the name of the player who holds the Scepter; null when he rules himself or the holder is away
 * @param playerUuid the player's id, so the talk joins the chat thread; null when not known
 * @param format the shape of the talk the topics already follow; the plain one when not set
 * @param traitor whether the player serves the empire by their deeds but answered against his plan
 */
public record MeetingNeededEvent(
        String eventId,
        Instant occurredAt,
        String meetingId,
        String playerName,
        Phase phase,
        Mood mood,
        int affinity,
        int independence,
        Stance stance,
        List<Topic> topics,
        Plan.Target village,
        Scheme scheme,
        String gossipAbout,
        DebtOwed debt,
        RequestAsk request,
        RequestNews lastRequest,
        LedgerFacts ledger,
        Faction side,
        String ruler,
        boolean traitor,
        MeetingFormat format,
        String playerUuid) implements BridgeMessage {

    /** A meeting that names no player id, the same as before talks were kept with the chat. */
    public MeetingNeededEvent(
            String eventId,
            Instant occurredAt,
            String meetingId,
            String playerName,
            Phase phase,
            Mood mood,
            int affinity,
            int independence,
            Stance stance,
            List<Topic> topics,
            Plan.Target village,
            Scheme scheme,
            String gossipAbout,
            DebtOwed debt,
            RequestAsk request,
            RequestNews lastRequest,
            LedgerFacts ledger,
            Faction side,
            String ruler,
            boolean traitor,
            MeetingFormat format) {
        this(eventId, occurredAt, meetingId, playerName, phase, mood, affinity, independence, stance, topics, village,
                scheme, gossipAbout, debt, request, lastRequest, ledger, side, ruler, traitor, format, null);
    }

    /** A meeting of the plain shape, the same as before the formats existed. */
    public MeetingNeededEvent(
            String eventId,
            Instant occurredAt,
            String meetingId,
            String playerName,
            Phase phase,
            Mood mood,
            int affinity,
            int independence,
            Stance stance,
            List<Topic> topics,
            Plan.Target village,
            Scheme scheme,
            String gossipAbout,
            DebtOwed debt,
            RequestAsk request,
            RequestNews lastRequest,
            LedgerFacts ledger,
            Faction side,
            String ruler,
            boolean traitor) {
        this(eventId, occurredAt, meetingId, playerName, phase, mood, affinity, independence, stance, topics, village,
                scheme, gossipAbout, debt, request, lastRequest, ledger, side, ruler, traitor, MeetingFormat.BALANCE, null);
    }

    /** A meeting that says nothing of the side or the ruler, the same as before they existed. */
    public MeetingNeededEvent(
            String eventId,
            Instant occurredAt,
            String meetingId,
            String playerName,
            Phase phase,
            Mood mood,
            int affinity,
            int independence,
            Stance stance,
            List<Topic> topics,
            Plan.Target village,
            Scheme scheme,
            String gossipAbout,
            DebtOwed debt,
            RequestAsk request,
            RequestNews lastRequest,
            LedgerFacts ledger) {
        this(eventId, occurredAt, meetingId, playerName, phase, mood, affinity, independence, stance, topics, village,
                scheme, gossipAbout, debt, request, lastRequest, ledger, null, null, false);
    }

    /** A meeting without a ledger of the player, the same as before the ledger existed. */
    public MeetingNeededEvent(
            String eventId,
            Instant occurredAt,
            String meetingId,
            String playerName,
            Phase phase,
            Mood mood,
            int affinity,
            int independence,
            Stance stance,
            List<Topic> topics,
            Plan.Target village,
            Scheme scheme,
            String gossipAbout,
            DebtOwed debt,
            RequestAsk request,
            RequestNews lastRequest) {
        this(eventId, occurredAt, meetingId, playerName, phase, mood, affinity, independence, stance, topics, village,
                scheme, gossipAbout, debt, request, lastRequest, null, null, null, false);
    }

    private static final int MIN_TOPICS = 2;
    private static final int MAX_TOPICS = 8;

    /** Null checks, a copy of the topics, then the topic and village rules. The schema bounds the text and numbers. */
    public MeetingNeededEvent {
        Objects.requireNonNull(eventId, "event_id");
        Objects.requireNonNull(occurredAt, "occurred_at");
        Objects.requireNonNull(meetingId, "meeting_id");
        Objects.requireNonNull(playerName, "player_name");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(mood, "mood");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(stance, "stance");
        topics = List.copyOf(Objects.requireNonNull(topics, "topics"));
        // The talk needs a few parts, and the wire refuses anything else, so the mod must not send it.
        if (topics.size() < MIN_TOPICS || topics.size() > MAX_TOPICS) {
            throw new IllegalArgumentException("topics must hold 2 to 7 parts");
        }
        // A talk always opens with a greeting and closes the meeting, so both ends are fixed.
        if (topics.get(0) != Topic.OPENING || topics.get(topics.size() - 1) != Topic.CLOSING) {
            throw new IllegalArgumentException("topics must start with opening and end with closing");
        }
        // A part is spoken once, so a repeat would make the talk say it twice.
        if (topics.stream().distinct().count() != topics.size()) {
            throw new IllegalArgumentException("topics must not repeat");
        }
        // The question, when asked, is the part right before the closing line, so the closing still ends the talk.
        int question = topics.indexOf(Topic.QUESTION);
        if (question >= 0 && question != topics.size() - 2) {
            throw new IllegalArgumentException("question must be second to last");
        }
        // The village is named only when the talk names it, and then it has to be given.
        if (topics.contains(Topic.VILLAGE) != (village != null)) {
            throw new IllegalArgumentException("village must be set exactly when topics include village");
        }
        // The question is about his plan, so it needs the scheme and the village the plan points at.
        if (topics.contains(Topic.QUESTION) && (scheme == null || village == null)) {
            throw new IllegalArgumentException("question needs scheme and village");
        }
        // The gossip names the player he talks about, so the name is given exactly when the talk gossips.
        if (topics.contains(Topic.GOSSIP) != (gossipAbout != null)) {
            throw new IllegalArgumentException("gossip_about must be set exactly when topics include gossip");
        }
        // The debt is stated exactly when the talk charges it, so the amount is never guessed.
        if (topics.contains(Topic.DEBT) != (debt != null)) {
            throw new IllegalArgumentException("debt must be set exactly when topics include debt");
        }
        // The request is asked exactly when the talk names it, and never together with a debt: one open request each.
        if (topics.contains(Topic.REQUEST) != (request != null)) {
            throw new IllegalArgumentException("request must be set exactly when topics include request");
        }
        if (request != null && debt != null) {
            throw new IllegalArgumentException("request and debt cannot be in one talk");
        }
    }

    /** The same event without a request or news: the talk asks none. */
    public MeetingNeededEvent(
            String eventId,
            Instant occurredAt,
            String meetingId,
            String playerName,
            Phase phase,
            Mood mood,
            int affinity,
            int independence,
            Stance stance,
            List<Topic> topics,
            Plan.Target village,
            Scheme scheme,
            String gossipAbout,
            DebtOwed debt) {
        this(eventId, occurredAt, meetingId, playerName, phase, mood, affinity, independence, stance, topics,
                village, scheme, gossipAbout, debt, null, null);
    }

    /** The same event without a debt, request or news: the talk charges and asks nothing. */
    public MeetingNeededEvent(
            String eventId,
            Instant occurredAt,
            String meetingId,
            String playerName,
            Phase phase,
            Mood mood,
            int affinity,
            int independence,
            Stance stance,
            List<Topic> topics,
            Plan.Target village,
            Scheme scheme,
            String gossipAbout) {
        this(eventId, occurredAt, meetingId, playerName, phase, mood, affinity, independence, stance, topics,
                village, scheme, gossipAbout, null);
    }
}
