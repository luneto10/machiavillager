package io.github.luneto10.machiavillager.minecraft.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * What every character of the empire shares, the Machiavillager and his soldiers: they never despawn, swim, and look
 * at players. A subclass adds its own goals after calling {@code super.registerGoals()}; these sit at the lowest
 * priorities, so anything the subclass adds wins.
 */
public abstract class NpcBody extends PathfinderMob {
    private static final float LOOK_DISTANCE = 8.0f;
    private static final int FLOAT_PRIORITY = 0;
    private static final int GUARD_PRIORITY = 1;
    private static final int LOOK_PRIORITY = 8;
    private static final int RANDOM_LOOK_PRIORITY = 9;

    protected NpcBody(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    /** The attributes every body has; a subclass adds its own on top, such as attack damage. */
    protected static AttributeSupplier.Builder baseAttributes(double maxHealth, double movementSpeed) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, maxHealth)
                .add(Attributes.MOVEMENT_SPEED, movementSpeed);
    }

    /** Makes this body defend itself and the empire: it attacks any monster it sees. Call once. */
    protected final void addGuardGoals(double speed) {
        goalSelector.addGoal(GUARD_PRIORITY, new MeleeAttackGoal(this, speed, true));
        targetSelector.addGoal(GUARD_PRIORITY, new NearestAttackableTargetGoal<>(this, Monster.class, true));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(FLOAT_PRIORITY, new FloatGoal(this));
        goalSelector.addGoal(LOOK_PRIORITY, new LookAtPlayerGoal(this, Player.class, LOOK_DISTANCE));
        goalSelector.addGoal(RANDOM_LOOK_PRIORITY, new RandomLookAroundGoal(this));
    }

    // A character, not a random mob: it stays until it dies.
    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }
}
