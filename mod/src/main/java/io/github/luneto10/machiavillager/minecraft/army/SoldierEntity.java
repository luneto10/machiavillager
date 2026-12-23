package io.github.luneto10.machiavillager.minecraft.army;

import io.github.luneto10.machiavillager.minecraft.npc.Dressed;
import io.github.luneto10.machiavillager.domain.look.Outfit;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.EntityDataAccessor;
import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.domain.army.SharedVoice;
import io.github.luneto10.machiavillager.domain.Barks;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.faction.FactionRules;
import io.github.luneto10.machiavillager.domain.faction.FactionRules.Reaction;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerEntity;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.npc.NpcBody;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import io.github.luneto10.machiavillager.domain.scepter.Throne;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;

/**
 * A recruited villager. It follows the Machiavillager, strolls near him as a patrol, attacks monsters (workers
 * excepted) and slowly heals. The Machiavillager does not fight monsters. The rank is kept as an entity tag, which the game already saves.
 */
public class SoldierEntity extends NpcBody implements Dressed {
    private static final String RANK_TAG_PREFIX = "machiavillager_rank:";
    // A rebel was conscripted while a player ruled; it follows the Machiavillager and never the player.
    private static final String REBEL_TAG = "machiavillager_rebel";
    private static final double MOVEMENT_SPEED = 0.3;
    private static final double FOLLOW_SPEED = 1.0;
    private static final double PATROL_SPEED = 0.6;
    // A soldier heals very little: one health point every ten seconds.
    private static final int REGEN_INTERVAL_TICKS = 200;
    private static final float REGEN_AMOUNT = 1.0f;
    // A soldier warns the same player at most this often, in ticks.
    private static final int WARN_COOLDOWN_TICKS = 400;
    private static final int WARN_CHECK_TICKS = 20;
    private static final long WARN_PAUSE_TICKS = 600;

    private static final Barks WARN_LINES = new Barks(
            "About face, rebel.",
            "The Empire sees you.",
            "One more step and you will regret it.");
    private static final Barks WARN_LINES_PT = new Barks(
            "Meia-volta, rebelde.",
            "O Império está de olho em você.",
            "Mais um passo e você vai se arrepender.");

    // The army speaks with one voice: of all the soldiers that want to warn, one does, then thirty seconds of quiet.
    private static final SharedVoice VOICE = new SharedVoice(WARN_PAUSE_TICKS);

    private long nextWarnTick;
    // When it first noticed the player it is wary of, or -1 when it notices nobody: the chase waits for the grace.
    private int noticedTick = -1;
    private int lastNoticeTick;
    // The aggression limit: when the current chase of a player began, and until when the soldier rests after one.
    private int chaseStartTick;
    private int restUntilTick;

    // The tags are read from the save after the constructor, so the guard goals are added on the first server tick.
    private boolean armed;

    private static final EntityDataAccessor<Integer> OUTFIT =
            SynchedEntityData.defineId(SoldierEntity.class, EntityDataSerializers.INT);
    private static final int OUTFIT_CHECK_TICKS = 20;

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OUTFIT, Outfit.SOLDIER.ordinal());
    }

    @Override
    public Outfit outfit() {
        return Outfit.values()[entityData.get(OUTFIT)];
    }

    // Once a second on the server: a new phase, rank or ruler changes the clothes.
    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && tickCount % OUTFIT_CHECK_TICKS == 1) {
            entityData.set(OUTFIT, Outfit.ofSoldier(rank(), isRebel()).ordinal());
        }
    }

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

    // What this soldier does about a player: read at the moment of choosing, so a changed faction counts at once.
    private Reaction reactionTo(LivingEntity player, ServerLevel level) {
        // A meeting is a truce: while he talks to a player the soldiers say nothing and lift no hand.
        if (meetingOn(level)) {
            return Reaction.IGNORE;
        }
        StoryData data = StoryData.get(level.getServer());
        return FactionRules.reaction(
                // A debtor of the Empire is an enemy until they pay, whatever side they are on.
                data.isDefaulter(player.getUUID()) ? Faction.RESISTANCE : data.standingOf(player.getUUID()),
                data.progress().phase(),
                rank(),
                distanceTo(player));
    }

    private static boolean meetingOn(ServerLevel level) {
        return MachiavillagerLookup.find(level.getServer()).map(MachiavillagerEntity::inMeeting).orElse(false);
    }

    private boolean chases(LivingEntity player, ServerLevel level) {
        if (tickCount < restUntilTick || noticedTick < 0 || reactionTo(player, level) != Reaction.CHASE) {
            return false;
        }
        return FactionRules.mayChase(tickCount - noticedTick, otherChasers(player, level));
    }

    // The soldiers near the player, other than this one, that are already after them.
    private int otherChasers(LivingEntity player, ServerLevel level) {
        return level.getEntitiesOfClass(
                        SoldierEntity.class,
                        player.getBoundingBox().inflate(FactionRules.WARN_RANGE),
                        other -> other != this && other.getTarget() == player)
                .size();
    }

    // Notices the nearest player it is wary of and warns them, once in a while, in the language of the world. The
    // warning comes first: even a soldier that will chase waits out the grace before it does.
    private void warnNearbyRebel(ServerLevel level) {
        Player player = level.getNearestPlayer(this, FactionRules.WARN_RANGE);
        if (player == null || reactionTo(player, level) == Reaction.IGNORE) {
            // Forgets the player after a few seconds out of sight, so a later meeting starts a new grace.
            if (tickCount - lastNoticeTick > WARN_COOLDOWN_TICKS / 4) {
                noticedTick = -1;
            }
            return;
        }
        if (noticedTick < 0) {
            noticedTick = tickCount;
        }
        lastNoticeTick = tickCount;
        if (tickCount >= nextWarnTick && VOICE.tryTake(level.getGameTime())) {
            nextWarnTick = tickCount + WARN_COOLDOWN_TICKS;
            NpcSpeech.say(this, NpcSpeech.inWorldLanguage(this, WARN_LINES, WARN_LINES_PT)
                    .pick(java.util.concurrent.ThreadLocalRandom.current()));
        }
    }

    @Override
    public void setTarget(LivingEntity target) {
        // A new chase of a player starts its clock.
        if (target instanceof Player && !(getTarget() instanceof Player)) {
            chaseStartTick = tickCount;
        }
        super.setTarget(target);
    }

    // The limit on aggression: a chase ends after a while or when the player runs away, and the soldier rests.
    private void limitChase(ServerLevel level) {
        // A meeting ends every chase of a player at once, even a revenge.
        if (getTarget() instanceof Player player
                && (meetingOn(level) || FactionRules.givesUp(tickCount - chaseStartTick, distanceTo(player)))) {
            setTarget(null);
            restUntilTick = tickCount + FactionRules.REST_TICKS;
        }
    }

    // The ruler leads: the Machiavillager, or the player who holds the Scepter.
    private LivingEntity leader() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        MinecraftServer server = serverLevel.getServer();
        Throne throne = StoryData.get(server).throne();
        // Soldiers obey whoever holds the Scepter, if that player is here; rebels never do.
        if (throne.heldByPlayer() && !isRebel()) {
            ServerPlayer ruler = server.getPlayerList().getPlayer(throne.holder());
            if (ruler != null) {
                return ruler;
            }
        }
        return MachiavillagerLookup.find(server).orElse(null);
    }

    /** Whether this soldier was conscripted under a player's reign and so serves only the Machiavillager. */
    public boolean isRebel() {
        return entityTags().contains(REBEL_TAG);
    }

    /** Makes this soldier a rebel. */
    public void markRebel() {
        addTag(REBEL_TAG);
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

    // A golden apple, as for curing a zombie villager, frees the soldier.
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.GOLDEN_APPLE)) {
            return super.mobInteract(player, hand);
        }
        if (level() instanceof ServerLevel level && player instanceof ServerPlayer serverPlayer) {
            Freeing.free(level, serverPlayer, this, held);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!armed) {
            armed = true;
            if (rank().fights()) {
                goalSelector.addGoal(1, new MeleeAttackGoal(this, FOLLOW_SPEED, true));
                targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true));
                // It hits back at whoever hits it, and in war the harder ranks chase the Resistance a short way.
                targetSelector.addGoal(1, new HurtByTargetGoal(this));
                targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                        this, Player.class, 10, true, false, this::chases));
            }
        }
        limitChase(level);
        if (tickCount % WARN_CHECK_TICKS == 0) {
            warnNearbyRebel(level);
        }
        if (tickCount % REGEN_INTERVAL_TICKS == 0) {
            heal(REGEN_AMOUNT);
        }
    }
}
