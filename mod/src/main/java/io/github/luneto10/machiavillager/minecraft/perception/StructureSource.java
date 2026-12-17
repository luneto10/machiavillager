package io.github.luneto10.machiavillager.minecraft.perception;

import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.perception.Facts;
import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import io.github.luneto10.machiavillager.domain.perception.QueryKind;
import io.github.luneto10.machiavillager.domain.perception.StructureKind;
import java.util.List;
import java.util.Optional;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;

/**
 * The nearest monument or mansion in the overworld, and fortress or bastion in the nether. All share the
 * locator, so they share its cache, cooldown and radius.
 */
final class StructureSource implements FactSource {
    private final Locator locator;

    StructureSource(Locator locator) {
        this.locator = locator;
    }

    @Override
    public QueryKind kind() {
        return QueryKind.STRUCTURE;
    }

    @Override
    public List<String> answer(Scene scene, QueryItem item) {
        Optional<StructureKind> kind = StructureKind.parse(item.arg());
        if (kind.isEmpty()) {
            return List.of(Facts.unknown(item.arg(), "a structure"));
        }
        String label = Wire.name(kind.get());
        return List.of(switch (kind.get()) {
            case MONUMENT -> locator.locate(scene, label, Level.OVERWORLD,
                    Locator.nearestTagged(StructureTags.ON_OCEAN_MONUMENT_MAPS));
            case MANSION -> locator.locate(scene, label, Level.OVERWORLD,
                    Locator.nearestTagged(StructureTags.ON_WOODLAND_MANSION_MAPS));
            case FORTRESS -> locator.locate(scene, label, Level.NETHER,
                    Locator.nearestKeyed(BuiltinStructures.FORTRESS));
            case BASTION -> locator.locate(scene, label, Level.NETHER,
                    Locator.nearestKeyed(BuiltinStructures.BASTION_REMNANT));
        });
    }
}
