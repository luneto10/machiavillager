package io.github.luneto10.machiavillager.minecraft.army;

import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.domain.faction.FactionRules;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.npc.NpcBody;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A recruited villager. It follows the Machiavillager, strolls near him as a patrol, attacks monsters (workers
 * excepted) and slowly heals. The Machiavillager does not fight monsters. The rank is kept as an entity tag, which the game already saves.
 */
public class SoldierEntity extends NpcBody {
    private static final String RANK_TAG_PREFIX = "machiavillager_rank:";
    private static final double MOVEMENT_SPEED = 0.3;
    private static final double FOLLOW_SPEED = 1.0;
    private static final double PATROL_SPEED = 0.6;
    // A soldier heals very little: one health point every ten seconds.
    private static final int REGEN_INTERVAL_TICKS = 200;
    private static final float REGEN_AMOUNT = 1.0f;

    // The tags are read from the save after the constructor, so the guard goals are added on the first server tick.
    private boolean armed;

    public SoldierEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        // The base values are the plain soldier's; setRank sets the ones of the real rank.
        return baseAttributes(Rank.SOLDIER.maxHealth(), MOVEMENT_SPEED)
                .add(Attributes.ATTACK_DAMAGE, Rank.SOLDIER.attackDamage());
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new FollowLeaderGoal(this, FOLLOW_SPEED, this::leader));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, PATROL_SPEED));
    }

    private static boolean isEnemy(net.minecraft.world.entity.LivingEntity target, ServerLevel level) {
        StoryData data = StoryData.get(level.getServer());
        return FactionRules.soldiersAttack(data.factionOf(target.getUUID()), data.progress().phase());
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
        applyStats(rank);
    }

    // The health and the hit of the rank; the soldier starts at full health.
    private void applyStats(Rank rank) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(rank.maxHealth());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(rank.attackDamage());
        setHealth((float) rank.maxHealth());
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
                // In war the Resistance is an enemy too: the faction and the phase are read at the moment of choosing.
                targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                        this, Player.class, 10, true, false, SoldierEntity::isEnemy));
            }
        }
        if (tickCount % REGEN_INTERVAL_TICKS == 0) {
            heal(REGEN_AMOUNT);
        }
    }
}
