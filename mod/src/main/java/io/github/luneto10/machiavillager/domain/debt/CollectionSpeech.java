package io.github.luneto10.machiavillager.domain.debt;

import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import java.util.ArrayList;
import java.util.List;

/** What he says to the face of a player whose debt ran out. Pure Java. */
public final class CollectionSpeech {
    private CollectionSpeech() {}

    /** In the regime: what the army took, and what is still owed, interest included. */
    public static List<String> collected(NpcLanguage language, String name, String item, int taken, int left) {
        boolean pt = language == NpcLanguage.PORTUGUESE_BR;
        String words = DebtReceipt.words(language, item);
        List<String> lines = new ArrayList<>();
        lines.add((pt ? "%s. Você não entregou o que me devia." : "%s. You did not deliver what you owed me.")
                .formatted(name));
        lines.add(taken > 0
                ? (pt ? "O exército levou %d %s de você, com os juros." : "The army took %d %s from you, interest and all.")
                        .formatted(taken, words)
                : (pt ? "Você não carregava nada para o exército levar." : "You carried nothing for the army to take."));
        if (left > 0) {
            lines.add((pt ? "Ainda me deve %d %s. Você tem um dia." : "You still owe me %d %s. You have one day.")
                    .formatted(left, words));
        }
        return lines;
    }

    /** A loyal player who missed too many deliveries. */
    public static List<String> deserted(NpcLanguage language, String name) {
        return language == NpcLanguage.PORTUGUESE_BR
                ? List.of("%s. Três entregas perdidas.".formatted(name), "Você é um desertor. Não é mais um dos meus.")
                : List.of("%s. Three deliveries missed.".formatted(name), "You are a deserter. You are not mine now.");
    }

    /** In war: the debtor is marked until what is left is paid. */
    public static List<String> marked(NpcLanguage language, String name, String item, int left) {
        boolean pt = language == NpcLanguage.PORTUGUESE_BR;
        return List.of(
                (pt ? "%s. Você não entregou, e estamos em guerra." : "%s. You did not deliver, and this is war.")
                        .formatted(name),
                (pt
                                ? "Os soldados vão te tratar como inimigo até me trazer %d %s."
                                : "Soldiers will treat you as an enemy until you bring me %d %s.")
                        .formatted(left, DebtReceipt.words(language, item)));
    }
}
