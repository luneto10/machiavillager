package io.github.luneto10.machiavillager.minecraft.army;

import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A recruited villager. It follows the Machiavillager, strolls near him as a patrol and, unless it is a worker,
 * guards by attacking monsters. The rank is kept as an entity tag, which the game already saves.
 */
public class SoldierEntity extends PathfinderMob {
    private static final String RANK_TAG_PREFIX = "machiavillager_rank:";
    private static final double MAX_HEALTH = 20.0;
    private static final double MOVEMENT_SPEED = 0.3;
    private static final double ATTACK_DAMAGE = 3.0;
    private static final double FOLLOW_SPEED = 1.0;
    private static final double PATROL_SPEED = 0.6;
    private static final float LOOK_DISTANCE = 8.0f;

    // The tags are read from the save after the constructor, so the guard goals are added on the first server tick.
    private boolean armed;

    public SoldierEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED)
                .add(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new FollowLeaderGoal(this, FOLLOW_SPEED, this::leader));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, PATROL_SPEED));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, LOOK_DISTANCE));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    // The Machiavillager leads for now; the Scepter holder takes over this in a later checkpoint step.
    private Mob leader() {
        return level() instanceof ServerLevel serverLevel
                ? MachiavillagerLookup.find(serverLevel.getServer()).orElse(null)
                : null;
    }

    /** The rank saved on this soldier; a soldier without one is a plain SOLDIER. */
    public Rank rank() {
        for (String tag : entityTags()) {
            if (tag.startsWith(RANK_TAG_PREFIX)) {
                return Rank.fromId(tag.substring(RANK_TAG_PREFIX.length())).orElse(Rank.SOLDIER);
            }
        }
        return Rank.SOLDIER;
    }

    /** Gives this soldier the rank, replacing the one it had. */
    public void setRank(Rank rank) {
        entityTags().stream()
                .filter(tag -> tag.startsWith(RANK_TAG_PREFIX))
                .toList()
                .forEach(this::removeTag);
        addTag(RANK_TAG_PREFIX + rank.id());
        equip(rank);
    }

    // Dresses the soldier for its rank. Nothing drops on death, so soldiers are no source of free gear.
    private void equip(Rank rank) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.isArmor() || slot == EquipmentSlot.MAINHAND) {
                setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        Loadout.of(rank).forEach((slot, item) -> {
            setItemSlot(slot, new ItemStack(item));
            setDropChance(slot, 0.0f);
        });
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!armed) {
            armed = true;
            if (rank().fights()) {
                goalSelector.addGoal(1, new MeleeAttackGoal(this, FOLLOW_SPEED, true));
                targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true));
            }
        }
    }

    // A soldier is not a random mob: it stays until it dies, and shows the name it had as a villager.
    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }
}
