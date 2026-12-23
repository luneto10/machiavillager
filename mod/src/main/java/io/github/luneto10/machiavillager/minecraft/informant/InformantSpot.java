package io.github.luneto10.machiavillager.minecraft.informant;

import io.github.luneto10.machiavillager.domain.informant.InformantRules;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.npc.SafeTeleport;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Where the informant may stand, and whether a player could see him there. Server thread only. */
public final class InformantSpot {
    private static final int ATTEMPTS = 48;
    private static final int MAX_HEIGHT_DIFFERENCE = 6;
    private static final double HEAD = 1.6;
    private static final double LEGS = 0.3;
    private static final double BLOCK_CENTER = 0.5;

    private InformantSpot() {}

    /**
     * A spot 12 to 20 blocks from the player that no player is looking at, but with a clear line to the player, so he
     * can be noticed. A roof or a place beside a wall or a fence wins. Empty when there is none.
     */
    static Optional<BlockPos> find(ServerLevel level, ServerPlayer target, PathfinderMob probe) {
        RandomSource random = target.getRandom();
        BlockPos best = null;
        int bestCover = -1;
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = InformantRules.MIN_DISTANCE
                    + random.nextDouble() * (InformantRules.MAX_DISTANCE - InformantRules.MIN_DISTANCE);
            int x = (int) Math.floor(target.getX() + Math.cos(angle) * radius);
            int z = (int) Math.floor(target.getZ() + Math.sin(angle) * radius);
            if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
                continue;
            }
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            Vec3 at = new Vec3(x + BLOCK_CENTER, pos.getY(), z + BLOCK_CENTER);
            if (Math.abs(pos.getY() - target.getY()) > MAX_HEIGHT_DIFFERENCE
                    || at.distanceTo(target.position()) < InformantRules.MIN_DISTANCE
                    || !SafeTeleport.isSafe(probe, pos)
                    || !clearLine(level, target, at.add(0, HEAD, 0))
                    || seenByAnyone(level, at)) {
                continue;
            }
            int cover = cover(level, pos, target);
            if (cover > bestCover) {
                best = pos;
                bestCover = cover;
            }
        }
        return Optional.ofNullable(best);
    }

    /** Whether any player could be looking at someone standing here. */
    public static boolean seenByAnyone(ServerLevel level, Vec3 feet) {
        return level.players().stream()
                .anyMatch(player -> !player.isSpectator()
                        && (sees(level, player, feet.add(0, HEAD, 0)) || sees(level, player, feet.add(0, LEGS, 0))));
    }

    /** Whether this player could be looking at the Machiavillager: he never needs a spy while he is right there. */
    static boolean seesMachi(ServerPlayer player) {
        ServerLevel level = player.level();
        return MachiavillagerLookup.find(level.getServer())
                .filter(machi -> machi.level() == level)
                .filter(machi -> sees(level, player, machi.position().add(0, HEAD, 0))
                        || sees(level, player, machi.position().add(0, LEGS, 0)))
                .isPresent();
    }

    private static boolean sees(ServerLevel level, ServerPlayer player, Vec3 point) {
        Vec3 toPoint = point.subtract(player.getEyePosition());
        double cosine = player.getViewVector(1.0f).dot(toPoint.normalize());
        return InformantRules.inView(cosine, toPoint.length()) && clearLine(level, player, point);
    }

    private static boolean clearLine(ServerLevel level, ServerPlayer player, Vec3 point) {
        return level.clip(new ClipContext(
                        player.getEyePosition(), point, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
    }

    // Half hidden is better: something at his side to lean against, or height over the player.
    private static int cover(ServerLevel level, BlockPos pos, ServerPlayer target) {
        int cover = pos.getY() - target.getY() >= 2 ? 1 : 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!level.getBlockState(pos.relative(side)).isAir()) {
                return cover + 1;
            }
        }
        return cover;
    }
}
