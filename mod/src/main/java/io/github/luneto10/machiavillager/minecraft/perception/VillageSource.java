package io.github.luneto10.machiavillager.minecraft.perception;

import io.github.luneto10.machiavillager.domain.perception.Facts;
import io.github.luneto10.machiavillager.domain.perception.LocateCache;
import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import io.github.luneto10.machiavillager.domain.perception.QueryKind;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.Level;

/**
 * The nearest village. A village he already knows costs nothing and is answered at once; only when none is known does
 * a rationed world search run. Villages are overworld only.
 */
final class VillageSource implements FactSource {
    private static final String LABEL = "village";

    private final Locator locator;

    VillageSource(Locator locator) {
        this.locator = locator;
    }

    @Override
    public QueryKind kind() {
        return QueryKind.VILLAGE;
    }

    @Override
    public List<String> answer(Scene scene, QueryItem item) {
        BlockPos origin = scene.origin();
        if (scene.level().dimension().equals(Level.OVERWORLD) && scene.knownVillage().isPresent()) {
            BlockPos known = scene.knownVillage().get();
            LocateCache.Spot spot = new LocateCache.Spot(known.getX(), known.getZ());
            return List.of(Facts.known(LABEL, spot, origin.getX(), origin.getZ()));
        }
        return List.of(locator.locate(
                scene, LABEL, Level.OVERWORLD, Locator.nearestTagged(StructureTags.VILLAGE)));
    }
}
