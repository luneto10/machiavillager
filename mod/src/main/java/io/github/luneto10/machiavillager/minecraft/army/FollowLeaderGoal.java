package io.github.luneto10.machiavillager.minecraft.army;

import java.util.EnumSet;
import java.util.function.Supplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

/** Walks after the leader until close enough, and rests while near. Moves only; who leads is the supplier's call. */
final class FollowLeaderGoal extends Goal {
    private static final double START_DISTANCE_SQR = 10.0 * 10.0;
    private static final double STOP_DISTANCE_SQR = 4.0 * 4.0;
    // The leader lookup walks every level, so it is refreshed once a second and not every tick.
    private static final int LOOKUP_INTERVAL_TICKS = 20;

    private final Mob mob;
    private final double speed;
    private final Supplier<? extends LivingEntity> leaderLookup;
    private LivingEntity leader;
    private int untilLookup;

    FollowLeaderGoal(Mob mob, double speed, Supplier<? extends LivingEntity> leaderLookup) {
        this.mob = mob;
        this.speed = speed;
        this.leaderLookup = leaderLookup;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (--untilLookup > 0 && leader == null) {
            return false;
        }
        if (untilLookup <= 0) {
            untilLookup = LOOKUP_INTERVAL_TICKS;
            leader = leaderLookup.get();
        }
        return leader != null && leader.isAlive() && mob.distanceToSqr(leader) > START_DISTANCE_SQR;
    }

    @Override
    public boolean canContinueToUse() {
        return leader != null && leader.isAlive() && mob.distanceToSqr(leader) > STOP_DISTANCE_SQR;
    }

    @Override
    public void tick() {
        mob.getNavigation().moveTo(leader, speed);
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        leader = null;
    }
}
