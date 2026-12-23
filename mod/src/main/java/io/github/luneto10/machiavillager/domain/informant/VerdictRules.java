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
        lines.add(new Phrase("%s. Stand still. We are going to talk about what you said.",
                "%s. Fique aí. Vamos conversar sobre o que você disse.").with(name));
        lines.add(new Phrase("My informant heard you: \"%s\". That is twice now that you speak against me.",
                "O meu Delator ouviu: \"%s\". É a segunda vez que você fala contra mim.").with(heard));
        lines.add(new Phrase("I called you one of mine. Today I call you a traitor.",
                "Eu te chamei de aliado. Hoje eu te chamo de traidor."));
        lines.add(taken > 0
                ? new Phrase("Your punishment: the army keeps %s of your emeralds.",
                        "Sua punição: o exército fica com %s das suas esmeraldas.").with(Integer.toString(taken))
                : new Phrase("You carry no emeralds for me to take. Count yourself lucky.",
                        "Você não carrega esmeraldas para eu tomar. Dê-se por sortudo."));
        lines.add(new Phrase(
                "My soldiers will watch you, and tomorrow the Gazette tells everyone. Agree with me at our next two "
                        + "meetings, and I may forget it.",
                "Meus soldados vão vigiar você, e amanhã o jornal conta para todos. Concorde comigo nas nossas "
                        + "próximas duas reuniões, e talvez eu esqueça."));
        return lines;
    }
}
