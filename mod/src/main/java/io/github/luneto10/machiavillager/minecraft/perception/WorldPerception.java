package io.github.luneto10.machiavillager.minecraft.perception;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.perception.Facts;
import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import io.github.luneto10.machiavillager.domain.perception.QueryKind;
import io.github.luneto10.machiavillager.domain.perception.QueryRules;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Answers the query items from his position, in the order asked. Holds one source per kind; this class only checks
 * the argument and guards each item. Server thread only, inside the action callback: every scan is bounded.
 */
public final class WorldPerception {
    private final Map<QueryKind, FactSource> sources = new EnumMap<>(QueryKind.class);

    /** Registers every kind's source. The locator is shared by the place-like kinds, so they share one cache. */
    public WorldPerception() {
        Locator locator = new Locator();
        register(new VillageSource(locator));
        register(new StructureSource(locator));
        register(new OreSource());
        register(new RecipeSource());
        register(new NearbySource());
        register(new PlayerSource());
        register(new WorldSource());
    }

    private void register(FactSource source) {
        sources.put(source.kind(), source);
    }

    /** The facts for these items, seen from the scene; at most {@link QueryRules#MAX_FACTS}. */
    public List<String> answer(Scene scene, List<QueryItem> queries) {
        List<String> facts = new ArrayList<>();
        for (QueryItem query : queries) {
            facts.addAll(answerSafely(scene, query));
        }
        return facts.stream().limit(QueryRules.MAX_FACTS).map(Facts::fit).toList();
    }

    // One bad item must not lose the others, so each is answered on its own.
    private List<String> answerSafely(Scene scene, QueryItem query) {
        try {
            return answerOne(scene, query);
        } catch (RuntimeException | LinkageError failure) {
            // Only the type is logged: the names asked for and the fact text stay out of the log.
            Machiavillager.LOGGER.warn("query {} could not be answered: {}",
                    Wire.name(query.kind()), failure.getClass().getSimpleName());
            return List.of(Facts.couldNotCheck(query.kind()));
        }
    }

    private List<String> answerOne(Scene scene, QueryItem query) {
        if (query.kind().needsArg() && query.arg() == null) {
            return List.of(Facts.noArg(query.kind()));
        }
        return sources.get(query.kind()).answer(scene, query);
    }
}
