package io.github.luneto10.machiavillager.minecraft.perception;

import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import io.github.luneto10.machiavillager.domain.perception.QueryKind;
import io.github.luneto10.machiavillager.domain.perception.WorldText;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The world around him: dimension, biome, time of day, weather, difficulty and light. Every read is in memory; the
 * time is the overworld clock, so the day words mean the same in every dimension.
 */
final class WorldSource implements FactSource {
    private static final String UNKNOWN_BIOME = "unknown";

    @Override
    public QueryKind kind() {
        return QueryKind.WORLD;
    }

    @Override
    public List<String> answer(Scene scene, QueryItem item) {
        Level level = scene.level();
        BlockPos origin = scene.origin();
        return WorldText.describe(new WorldText.Snapshot(
                level.dimension().identifier().toString(),
                biome(level, origin),
                level.getOverworldClockTime(),
                level.isRaining(),
                level.isThundering(),
                level.getDifficulty().getSerializedName(),
                level.getMaxLocalRawBrightness(origin)));
    }

    private static String biome(Level level, BlockPos origin) {
        return level.getBiome(origin).unwrapKey()
                .map(key -> key.identifier().toString())
                .orElse(UNKNOWN_BIOME);
    }
}
