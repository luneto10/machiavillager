package io.github.luneto10.machiavillager.domain.meeting;

import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.story.Phase;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;

/**
 * Picks the format of a summoned meeting by dice, so the talks do not repeat. Four rules shape the dice: never the
 * same format twice in a row, a format waiting longer weighs more (the rare confession becomes the prize), a format
 * of another intensity than the last talk weighs double (tension, then relief), and each format needs its state.
 * Pure: the random draw is passed in.
 */
public final class MeetingFormats {
    /** How many past meetings are remembered. */
    public static final int MEMORY = 8;

    private static final int WAIT_CAP = 6;
    private static final int CONTRAST_FACTOR = 2;
    private static final int WARM_FROM = 30;
    private static final int CONFIDING_FROM = 40;
    private static final int BARGAIN_FROM = 50;

    // Intensity: 1 relaxed, 2 proud, 3 tense. The base weight is what an ordinary meeting gives it.
    private record Rule(MeetingFormat format, int intensity, int base, Predicate<Briefing> applies) {}

    private static final List<Rule> RULES = List.of(
            new Rule(MeetingFormat.BALANCE, 1, 2, b -> true),
            new Rule(MeetingFormat.ANECDOTE, 1, 2, b -> b.affinity() >= WARM_FROM),
            new Rule(MeetingFormat.GLOAT, 2, 2, b -> b.phase().compareTo(Phase.REGIME) >= 0),
            new Rule(MeetingFormat.INTERROGATION, 3, 2, b -> b.stance() == Stance.DISSIDENT || b.affinity() < WARM_FROM),
            new Rule(MeetingFormat.DECREE, 2, 2, b -> b.phase().compareTo(Phase.REGIME) >= 0),
            new Rule(MeetingFormat.BARGAIN, 2, 2, b -> b.affinity() >= BARGAIN_FROM && b.stance() != Stance.DISSIDENT),
            // The commission needs a request in this very talk, and it is the main point, so it weighs more.
            new Rule(MeetingFormat.COMMISSION, 2, 4, b -> b.request() != null),
            new Rule(
                    MeetingFormat.CONFESSION,
                    3,
                    1,
                    b -> b.stance() != Stance.DISSIDENT && b.affinity() >= CONFIDING_FROM));

    private MeetingFormats() {}

    /** The format for this meeting. {@code recent} holds the last formats, newest last. */
    public static MeetingFormat pick(Briefing briefing, List<MeetingFormat> recent, DoubleSupplier random) {
        MeetingFormat last = recent.isEmpty() ? null : recent.get(recent.size() - 1);
        int lastIntensity = RULES.stream()
                .filter(rule -> rule.format() == last)
                .mapToInt(Rule::intensity)
                .findFirst()
                .orElse(0);

        List<Rule> options = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        int total = 0;
        for (Rule rule : RULES) {
            // Guard clauses: a format out of state, or the one just used, is not on the table.
            if (rule.format() == last || !rule.applies().test(briefing)) {
                continue;
            }
            int weight = rule.base() + waited(rule.format(), recent);
            weight *= rule.intensity() != lastIntensity ? CONTRAST_FACTOR : 1;
            options.add(rule);
            weights.add(weight);
            total += weight;
        }
        // Balance always applies, so it is empty only when balance itself was the last one.
        if (options.isEmpty()) {
            return MeetingFormat.BALANCE;
        }

        // The draw is always taken, so the sequence stays fixed.
        double draw = random.getAsDouble() * total;
        for (int index = 0; index < options.size(); index++) {
            draw -= weights.get(index);
            if (draw < 0) {
                return options.get(index).format();
            }
        }
        return options.get(options.size() - 1).format();
    }

    // Meetings since the format was last used, capped; never used counts as the cap.
    private static int waited(MeetingFormat format, List<MeetingFormat> recent) {
        int index = recent.lastIndexOf(format);
        return index < 0 ? WAIT_CAP : Math.min(WAIT_CAP, recent.size() - 1 - index);
    }
}
