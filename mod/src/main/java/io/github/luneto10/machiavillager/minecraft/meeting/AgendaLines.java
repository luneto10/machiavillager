package io.github.luneto10.machiavillager.minecraft.meeting;

import io.github.luneto10.machiavillager.domain.debt.DebtOwed;
import io.github.luneto10.machiavillager.domain.debt.ItemRules;
import io.github.luneto10.machiavillager.domain.debt.RequestAsk;

import io.github.luneto10.machiavillager.domain.Barks;
import io.github.luneto10.machiavillager.domain.lines.LineRules;
import io.github.luneto10.machiavillager.domain.meeting.MeetingScripts;
import io.github.luneto10.machiavillager.domain.meeting.SummonAgenda;
import io.github.luneto10.machiavillager.domain.meeting.Topic;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Plan;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

/** The spoken lines of a summoned meeting, one per agenda topic. Text only: no world access. */
public final class AgendaLines {
    private static final Barks OPENING_LINES = new Barks(
            "%s! Mandatory meeting. Agenda: me.",
            "Ah, %s. Sit. Metaphorically.");
    private static final String STATUS_PARTNER = "I've been thinking about friendship. And logistics.";
    private static final String STATUS_SEEDS = "I've been thinking about organization. Leadership. Hats.";
    private static final String STATUS_PROPOSAL = "I have a proposal for you. Think big. Think me.";
    private static final String STATUS_REGIME = "The village runs smoothly now. Mostly because of me.";
    private static final String STATUS_WAR = "There are traitors among us. Not you. Probably.";
    private static final String VILLAGE_LINE = "The village at %d, %d. Too many emeralds, too few leaders.";
    private static final String VILLAGE_UNKNOWN_LINE = "Which village? Never mind.";
    private static final String GOSSIP_LINE = "Have you heard about %s? Keep your distance from them.";
    private static final String DEBT_LINE = "You still owe me %d of your %s. Pay up.";
    // Only the fallback: a request is tracked only when the backend's talk arrives, so this line asks without binding.
    private static final String REQUEST_LINE = "I could use %d %s. Think about it.";
    private static final String BOND_CLOSE_LINE = "You are one of the few people I tolerate. Don't ruin it.";
    private static final String BOND_COLD_LINE = "We need to talk about your attitude. Later. In writing.";
    private static final String INDEPENDENCE_LINE =
            "I've been doing things on my own lately. I don't need a babysitter.";
    // Fixed text only: the question has no pool, so this is what the player hears in every case.
    private static final String QUESTION_LINE = "Will you stand with me, or against me?";
    private static final String CONFESSION_LINE = "I once lost something. A hat. Never mind. Forget it.";
    private static final String ANECDOTE_LINE = "When I was young, a pigeon stole my crown. I forgave nobody.";
    private static final String GLOAT_LINE = "Look at this empire. Admire it. Slowly.";
    private static final String INTERROGATION_LINE = "Where have you been lately? And who saw you there?";
    private static final String DECREE_LINE = "New law: all hats now belong to the empire. Mine especially.";
    private static final String BARGAIN_LINE = "Be loyal, and I will remember it. Fondly. Eventually.";
    private static final Barks CLOSING_LINES = new Barks(
            "That's all. You may go. For now.",
            "Meeting adjourned. Tell no one.");

    private AgendaLines() {}

    /**
     * One line per topic, in agenda order. A whole talk from the backend ({@code script}, empty when none arrived) wins
     * line by line. Otherwise {@code pooled} gives the backend's line for a topic, if its pool has one; the written text
     * below is the fallback while the pool is empty.
     */
    public static List<String> render(
            List<Topic> topics,
            String playerName,
            Phase phase,
            Optional<Plan.Target> village,
            int affinity,
            String gossipAbout,
            DebtOwed debt,
            RequestAsk request,
            List<String> script,
            Function<Topic, Optional<String>> pooled) {
        List<String> lines = new ArrayList<>();
        for (int index = 0; index < topics.size(); index++) {
            Topic topic = topics.get(index);
            lines.add(MeetingScripts.lineAt(script, index, topics.size())
                    .orElseGet(() -> lineFor(
                            topic, playerName, phase, village, affinity, gossipAbout, debt, request, pooled)));
        }
        return List.copyOf(lines);
    }

    private static String lineFor(
            Topic topic,
            String playerName,
            Phase phase,
            Optional<Plan.Target> village,
            int affinity,
            String gossipAbout,
            DebtOwed debt,
            RequestAsk request,
            Function<Topic, Optional<String>> pooled) {
        // A village line needs a village to name; without one the pool is not asked and the written text speaks.
        Optional<String> scripted =
                topic == Topic.VILLAGE && village.isEmpty() ? Optional.empty() : pooled.apply(topic);
        if (scripted.isPresent()) {
            Plan.Target at = village.orElse(new Plan.Target(0, 0));
            return LineRules.fill(scripted.get(), playerName, at.x(), at.z());
        }

        // Exhaustive: a new topic must get its words before this compiles.
        return switch (topic) {
            case OPENING -> OPENING_LINES.pick(ThreadLocalRandom.current()).formatted(playerName);
            case STATUS -> statusLine(phase);
            case VILLAGE -> villageLine(village);
            case GOSSIP -> GOSSIP_LINE.formatted(gossipAbout);
            case DEBT -> DEBT_LINE.formatted(debt.remaining(), ItemRules.words(debt.item()));
            case REQUEST -> REQUEST_LINE.formatted(request.amount(), ItemRules.words(request.item()));
            case BOND -> affinity >= SummonAgenda.CLOSE_BOND_AFFINITY ? BOND_CLOSE_LINE : BOND_COLD_LINE;
            case INDEPENDENCE -> INDEPENDENCE_LINE;
            case QUESTION -> QUESTION_LINE;
            case CONFESSION -> CONFESSION_LINE;
            case ANECDOTE -> ANECDOTE_LINE;
            case GLOAT -> GLOAT_LINE;
            case INTERROGATION -> INTERROGATION_LINE;
            case DECREE -> DECREE_LINE;
            case BARGAIN -> BARGAIN_LINE;
            case CLOSING -> CLOSING_LINES.pick(ThreadLocalRandom.current());
        };
    }

    private static String statusLine(Phase phase) {
        return switch (phase) {
            case PARTNER -> STATUS_PARTNER;
            case SEEDS -> STATUS_SEEDS;
            case PROPOSAL -> STATUS_PROPOSAL;
            case REGIME -> STATUS_REGIME;
            case WAR -> STATUS_WAR;
        };
    }

    private static String villageLine(Optional<Plan.Target> village) {
        // The agenda only lists the village when one is known, but the text must still be safe without it.
        return village
                .map(at -> VILLAGE_LINE.formatted(at.x(), at.z()))
                .orElse(VILLAGE_UNKNOWN_LINE);
    }
}
