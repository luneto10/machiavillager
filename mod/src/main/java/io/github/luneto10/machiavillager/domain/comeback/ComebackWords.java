package io.github.luneto10.machiavillager.domain.comeback;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** What a player types to ask for a way back, to take the price or to refuse it. Read by the game, not by a model. */
public final class ComebackWords {
    private static final List<String> ASKS = List.of(
            "quero voltar", "quero entrar", "quero me juntar", "i want back", "i want to come back", "i want to join");
    private static final List<String> YES = List.of("sim", "aceito", "fechado", "yes", "deal", "accept");
    private static final List<String> NO = List.of("nao", "recuso", "no", "refuse");

    private ComebackWords() {}

    public static boolean asks(String line) {
        String plain = plain(line);
        return ASKS.stream().anyMatch(plain::contains);
    }

    public static boolean accepts(String line) {
        return YES.contains(firstWord(line));
    }

    public static boolean refuses(String line) {
        return NO.contains(firstWord(line));
    }

    private static String firstWord(String line) {
        return plain(line).split(" ", 2)[0];
    }

    // Lower case, no accents, no punctuation, single spaces.
    private static String plain(String line) {
        return Normalizer.normalize(line, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .strip();
    }
}
