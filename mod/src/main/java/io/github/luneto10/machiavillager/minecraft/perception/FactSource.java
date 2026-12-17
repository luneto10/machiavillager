package io.github.luneto10.machiavillager.minecraft.perception;

import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import io.github.luneto10.machiavillager.domain.perception.QueryKind;
import java.util.List;

/**
 * Answers the items of one query kind. One class per kind: adding a kind means one new class and one registration
 * in {@link WorldPerception}. A source may throw; the caller turns that into a "could not check" fact.
 */
interface FactSource {

    /** The kind this source answers. */
    QueryKind kind();

    /** The facts for one item, from the scene. */
    List<String> answer(Scene scene, QueryItem item);
}
