package io.github.luneto10.machiavillager.domain.comeback;

import io.github.luneto10.machiavillager.domain.debt.DebtReceipt;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Phrase;
import java.util.List;
import java.util.stream.Collectors;

/** What he says about the way back, in both languages. Pure Java. */
public final class ComebackSpeech {
    public static final Phrase LAPSED =
            new Phrase("Time is up. Ask me again in three days.", "O prazo acabou. Volte a pedir em três dias.");
    public static final Phrase REFUSED =
            new Phrase("Then stay where you are.", "Então fique onde está.");
    public static final Phrase ACCEPTED = new Phrase(
            "Deal. Bring it and put it in my hand.", "Fechado. Traga e entregue na minha mão.");
    public static final Phrase TAKEN_BACK =
            new Phrase("%s is one of mine again.", "%s voltou a ser um dos meus.");

    private ComebackSpeech() {}

    /** The price named to their face, with the question. */
    public static List<String> offer(
            NpcLanguage language, String name, boolean deserter, List<ComebackRules.Part> price) {
        int days = deserter ? ComebackRules.DESERTER_DAYS : ComebackRules.REBEL_DAYS;
        boolean pt = language == NpcLanguage.PORTUGUESE_BR;
        return List.of(
                (deserter
                                ? pt ? "%s. Você quer voltar." : "%s. You want back in."
                                : pt ? "%s. Você quer entrar." : "%s. You want to join.")
                        .formatted(name),
                (pt ? "O preço: %s, em %d dias." : "The price: %s, within %d days.")
                        .formatted(words(language, price), days),
                pt ? "Aceita? Responda sim ou não." : "Do you accept? Answer yes or no.");
    }

    /** The items as he says them, joined by "and". */
    public static String words(NpcLanguage language, List<ComebackRules.Part> price) {
        return price.stream()
                .map(part -> part.count() + " " + DebtReceipt.words(language, part.item()))
                .collect(Collectors.joining(language == NpcLanguage.PORTUGUESE_BR ? " e " : " and "));
    }
}
