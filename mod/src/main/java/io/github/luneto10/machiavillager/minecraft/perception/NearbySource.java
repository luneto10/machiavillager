package io.github.luneto10.machiavillager.minecraft.perception;

import io.github.luneto10.machiavillager.domain.perception.NearbyText;
import io.github.luneto10.machiavillager.domain.perception.NearbyText.Kind;
import io.github.luneto10.machiavillager.domain.perception.NearbyText.Sighting;
import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import io.github.luneto10.machiavillager.domain.perception.QueryKind;
import io.github.luneto10.machiavillager.domain.perception.QueryRules;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The living things near him. One box query; then distance first, players ahead of mobs, and only then the limit, so
 * the nearest players are never cut off by far mobs. Other Machiavillagers, spectators and invisible players are not
 * listed.
 */
final class NearbySource implements FactSource {

    @Override
    public QueryKind kind() {
        return QueryKind.NEARBY;
    }

    @Override
    public List<String> answer(Scene scene, QueryItem item) {
        return NearbyText.describe(sightings(scene.level(), scene.origin()));
    }

    private static List<Sighting> sightings(ServerLevel level, BlockPos origin) {
        AABB box = new AABB(origin).inflate(QueryRules.NEARBY_RANGE_BLOCKS);
        Vec3 center = Vec3.atCenterOf(origin);
        double rangeSquared = (double) QueryRules.NEARBY_RANGE_BLOCKS * QueryRules.NEARBY_RANGE_BLOCKS;
        return level.getEntitiesOfClass(LivingEntity.class, box, NearbySource::listable)
                .stream()
                .filter(entity -> entity.distanceToSqr(center) <= rangeSquared)
                .sorted(playersThenNearest(center))
                .limit(QueryRules.NEARBY_LIMIT)
                .map(entity -> sighting(entity, center))
                .toList();
    }

    private static boolean listable(LivingEntity entity) {
        if (entity instanceof MachiavillagerEntity) {
            return false;
        }
        return !(entity instanceof Player player) || (!player.isSpectator() && !player.isInvisible());
    }

    private static Comparator<LivingEntity> playersThenNearest(Vec3 center) {
        return Comparator.<LivingEntity>comparingInt(entity -> entity instanceof Player ? 0 : 1)
                .thenComparingDouble(entity -> entity.distanceToSqr(center));
    }

    private static Sighting sighting(LivingEntity entity, Vec3 center) {
        int blocks = (int) Math.round(Math.sqrt(entity.distanceToSqr(center)));
        int health = Math.round(entity.getHealth());
        if (entity instanceof Player player) {
            return new Sighting(Kind.PLAYER, player.getGameProfile().name(), health, blocks);
        }
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
        boolean hostile = entity instanceof Enemy || entity.getType().getCategory() == MobCategory.MONSTER;
        return new Sighting(hostile ? Kind.HOSTILE : Kind.OTHER, type, health, blocks);
    }
}
