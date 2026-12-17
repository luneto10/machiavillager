package io.github.luneto10.machiavillager.minecraft.perception;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.perception.Facts;
import io.github.luneto10.machiavillager.domain.perception.LocateCache;
import io.github.luneto10.machiavillager.domain.perception.QueryRules;
import io.github.luneto10.machiavillager.domain.time.Cooldown;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Answers "where is X" for every place-like kind. Owns the one locate cache and the one locate cooldown, so the
 * costly world search is rationed across kinds. Server thread only.
 */
final class Locator {
    // A locate longer than this is worth a log line; quicker ones stay quiet.
    private static final long SLOW_MILLIS = 50;

    private final LocateCache locates = new LocateCache(QueryRules.CACHE_MAX_ENTRIES);
    private final Cooldown cooldown = new Cooldown(QueryRules.LOCATE_COOLDOWN_TICKS);

    /** One world search for the nearest place of a kind. This is the only call that may be slow. */
    @FunctionalInterface
    interface Search {
        Optional<LocateCache.Spot> run(ServerLevel level, BlockPos origin);
    }

    /** The search for the nearest structure carrying this tag, within the locate radius. */
    static Search nearestTagged(TagKey<Structure> tag) {
        return (level, origin) -> spotOf(
                level.findNearestMapStructure(tag, origin, QueryRules.SEARCH_RADIUS_CHUNKS, false));
    }

    /** The search for the nearest structure with this key, for kinds that have no tag in 26.3. */
    static Search nearestKeyed(ResourceKey<Structure> key) {
        return (level, origin) -> {
            Holder.Reference<Structure> holder =
                    level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(key);
            return spotOf(level.findNearestMapStructure(
                    HolderSet.direct(holder), origin, QueryRules.SEARCH_RADIUS_CHUNKS, false));
        };
    }

    /**
     * The fact for where {@code label} is, seen from the scene's origin. A remembered answer is used first and is not
     * rationed; only a fresh search uses the cooldown. Other dimensions are refused without any search.
     */
    String locate(Scene scene, String label, ResourceKey<Level> dimension, Search search) {
        ServerLevel level = scene.level();
        if (!level.dimension().equals(dimension)) {
            return Facts.notHere(label);
        }
        BlockPos origin = scene.origin();
        int x = origin.getX();
        int z = origin.getZ();
        long now = level.getGameTime();
        if (!locates.contains(label, x, z, now)) {
            if (!cooldown.tryUse(now)) {
                return Facts.notChecked(label);
            }
            locates.put(label, x, z, timedSearch(search, level, origin), now);
        }
        return locates.get(label, x, z)
                .map(spot -> Facts.nearest(label, spot, x, z))
                .orElseGet(() -> Facts.noneWithin(label));
    }

    private static Optional<LocateCache.Spot> timedSearch(Search search, ServerLevel level, BlockPos origin) {
        long start = System.nanoTime();
        Optional<LocateCache.Spot> found = search.run(level, origin);
        long millis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        if (millis > SLOW_MILLIS) {
            Machiavillager.LOGGER.info("Locate search took {} ms", millis);
        }
        return found;
    }

    private static Optional<LocateCache.Spot> spotOf(BlockPos found) {
        return Optional.ofNullable(found).map(pos -> new LocateCache.Spot(pos.getX(), pos.getZ()));
    }
}
