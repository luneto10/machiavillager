package io.github.luneto10.machiavillager.domain.informant;

import io.github.luneto10.machiavillager.domain.language.Phrase;
import java.util.ArrayList;
import java.util.List;

/** What a traitor loses, and what he says when he calls them in to tell them. Pure Java. */
public final class VerdictRules {
    private VerdictRules() {}

    /** The emeralds taken from a traitor carrying this many: half, rounded up. */
    public static int fine(int carried) {
        return (Math.max(0, carried) + 1) / 2;
    }

    /** His lines at the meeting, in order: who, what was heard, the verdict, the price and the way back. */
    public static List<Phrase> speech(String name, String heard, int taken) {
        List<Phrase> lines = new ArrayList<>();
        lines.add(new Phrase("%s. Stand still.", "%s. Fique aí.").with(name));
        lines.add(new Phrase("My informant heard you, twice: \"%s\".", "O meu Delator ouviu você duas vezes: \"%s\".")
                .with(heard));
        lines.add(new Phrase("You are a traitor.", "Você é um traidor."));
        lines.add(taken > 0
                ? new Phrase("The army keeps %s of your emeralds.", "O exército fica com %s das suas esmeraldas.")
                        .with(Integer.toString(taken))
                : new Phrase("No emeralds to take. Lucky you.", "Sem esmeraldas para tomar. Sorte sua."));
        lines.add(new Phrase(
                "Soldiers will shun you and the informant will watch you. Agree at your next two meetings to be forgiven.",
                "Os soldados vão te evitar e o Delator vai te vigiar. Concorde nas próximas duas reuniões para ser perdoado."));
        return lines;
    }
}
