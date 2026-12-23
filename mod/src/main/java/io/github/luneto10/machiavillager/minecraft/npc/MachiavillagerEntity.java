package io.github.luneto10.machiavillager.minecraft.npc;

import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.look.Face;
import io.github.luneto10.machiavillager.domain.look.Outfit;
import io.github.luneto10.machiavillager.minecraft.look.FacePayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.EntityDataAccessor;
import io.github.luneto10.machiavillager.domain.Barks;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.NpcAction;

import io.github.luneto10.machiavillager.minecraft.behavior.NpcBrain;
import io.github.luneto10.machiavillager.minecraft.comeback.Comebacks;
import io.github.luneto10.machiavillager.minecraft.debt.DebtPayments;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.attributes.Attributes;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import io.github.luneto10.machiavillager.minecraft.ModItems;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** The Machiavillager NPC. Act 1 body: follows the nearest player, wanders, talks when clicked. */
public class MachiavillagerEntity extends NpcBody implements Dressed {
    private static final int TICKS_PER_SECOND = 20;

    // He is far stronger than any soldier: a boss, not a villager. Armor and knockback resistance keep him standing.
    private static final double MAX_HEALTH = 200.0;
    private static final double ATTACK_DAMAGE = 12.0;
    private static final double ARMOR = 12.0;
    private static final double KNOCKBACK_RESISTANCE = 0.6;
    private static final double MOVEMENT_SPEED = 0.3;
    private static final double FOLLOW_SPEED = 1.0;   // multiplier of MOVEMENT_SPEED
    private static final double STROLL_SPEED = 0.6;

    private static final Barks CLICK_LINES_PT = new Barks(
            "Precisa de algo, parceiro? Eu tenho... oportunidades.",
            "Sabe quantas esmeraldas aquela vila está acumulando? Eu contei.",
            "Amizade é um investimento. Espero retorno.",
            "Psiu. Estou planejando. Nada ilegal. Ainda.",
            "Você é meu favorito. O último favorito também era.",
            "Casa bonita. Pega fogo fácil, né? Só comentando, como amigo.",
            "Sabe o bode que me cabeceava? Não precisa mais se preocupar. Ninguém precisa.",
            "Arrumei sua cama. Já sei até quanto tempo você dorme.");

    private static final Barks CLICK_LINES = new Barks(
            "Need something, partner? I have... opportunities.",
            "Do you know how many emeralds that village is hoarding? I counted.",
            "Friendship is an investment. I expect returns.",
            "Shh. I'm planning. Nothing illegal. Yet.",
            "You're my favorite. So was the last favorite.",
            "Nice house. Burns easily, doesn't it? Just saying, as a friend.",
            "Remember the goat that head-butted me? No need to worry anymore. For anyone.",
            "I made your bed. I know how long you sleep now.");

    // Set by the bridge while an action speaks; not saved, since speech never outlives the server session.
    private boolean speaking;
    private final NpcBrain brain = new NpcBrain(this::isSpeaking);

    private static final EntityDataAccessor<Integer> OUTFIT =
            SynchedEntityData.defineId(MachiavillagerEntity.class, EntityDataSerializers.INT);
    private static final int OUTFIT_CHECK_TICKS = 20;

    private static final int FACE_SEND_TICKS = 10;
    private static final int OFFENCE_SHOWS_TICKS = 10 * TICKS_PER_SECOND;
    // Game time until which he still glares at each player. Not saved: an expression does not outlive the session.
    private final Map<UUID, Long> glaringUntil = new HashMap<>();

    /** He shows this player an angry face for a few seconds. Server thread only. */
    public void offendedBy(UUID player) {
        glaringUntil.put(player, level().getGameTime() + OFFENCE_SHOWS_TICKS);
        brain.offended(level().getGameTime());
    }

    /** Someone paid attention to him, which ends boredom. Server thread only. */
    public void noticed() {
        brain.noticed(level().getGameTime());
    }

    // Each player who sees him gets their own face. Resent on a timer, so late joiners need no special case.
    private void sendFaces(ServerLevel level) {
        Relationships relationships = StoryData.get(level.getServer()).relationships();
        for (ServerPlayer player : PlayerLookup.tracking(this)) {
            if (ServerPlayNetworking.canSend(player, FacePayload.TYPE)) {
                boolean offended = glaringUntil.getOrDefault(player.getUUID(), 0L) > level.getGameTime();
                Face face = Face.of(relationships.affinityOf(player.getUUID()), mood(), offended);
                ServerPlayNetworking.send(player, new FacePayload(getId(), face.ordinal()));
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OUTFIT, Outfit.MACHIAVILLAGER_PARTNER.ordinal());
    }

    @Override
    public Outfit outfit() {
        return Outfit.values()[entityData.get(OUTFIT)];
    }

    // Once a second on the server: a new phase, rank or ruler changes the clothes.
    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel serverLevel && tickCount % FACE_SEND_TICKS == 0) {
            sendFaces(serverLevel);
        }
        if (level() instanceof ServerLevel level && tickCount % OUTFIT_CHECK_TICKS == 1) {
            entityData.set(OUTFIT, Outfit.ofMachiavillager(
                StoryData.get(level.getServer()).progress().phase(),
                StoryData.get(level.getServer()).throne().heldByPlayer()).ordinal());
        }
    }

    public MachiavillagerEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return baseAttributes(MAX_HEALTH, MOVEMENT_SPEED)
                .add(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE)
                .add(Attributes.ARMOR, ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE);
    }

    // Lower number = higher priority. Goals sharing a flag (MOVE/LOOK) compete; different flags run together.
    @Override
    protected void registerGoals() {
        super.registerGoals();
        // brain is still null while the Mob constructor calls registerGoals(). The method references are only
        // invoked later, at tick time, when brain exists, so this is safe.
        goalSelector.addGoal(1, new MeetingGoal(this, this::brainMeetingPartner));
        goalSelector.addGoal(2, new FollowPlayerGoal(
                this, FOLLOW_SPEED, this::brainFollowTarget, this::brainTryStartCatchUp, this::brainCatchUpLine));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
    }

    /** The village he already knows, read from his brain. Never searches. */
    public Optional<BlockPos> knownVillage() {
        return level() instanceof ServerLevel serverLevel
                ? brain.knownVillage(serverLevel.getServer())
                : Optional.empty();
    }

    private Player brainFollowTarget() {
        return level() instanceof ServerLevel serverLevel ? brain.followTarget(serverLevel) : null;
    }

    private Player brainMeetingPartner() {
        return level() instanceof ServerLevel serverLevel ? brain.meetingPartner(serverLevel) : null;
    }

    // Starts the catch-up cooldown when it answers true, so the goal asks only when it is about to teleport.
    private boolean brainTryStartCatchUp(PathfinderMob mob, Player player) {
        return brain.tryStartCatchUp(player, mob);
    }

    private Optional<String> brainCatchUpLine(Player player) {
        return level() instanceof ServerLevel serverLevel ? brain.catchUpLine(serverLevel, player) : Optional.empty();
    }

    /** True while a bridge speech is running. The brain makes no decision meanwhile. Server thread only. */
    public boolean isSpeaking() {
        return speaking;
    }

    /** Marks the start and end of a bridge speech. Server thread only. */
    public void setSpeaking(boolean speaking) {
        this.speaking = speaking;
    }

    /** True while a meeting owns him: a warning, a pull, or the talk itself. */
    public boolean inMeeting() {
        return brain.inMeeting();
    }

    /** Dev: forces a new decision on the next tick. */
    public void forceDecision() {
        brain.decideNow();
    }

    /** Dev: makes him act on this action now, skipping his dice. */
    public void forceAction(NpcAction action) {
        if (level() instanceof ServerLevel serverLevel) {
            brain.forceAction(this, serverLevel, action);
        }
    }

    /** He goes to this player, who called him. The caller already checked the come rule. Server thread only. */
    public void comeTo(ServerPlayer player) {
        if (level() instanceof ServerLevel serverLevel) {
            brain.comeTo(this, serverLevel, player);
        }
    }

    /** The player he follows, or empty when he follows nobody. Server thread only. */
    public Optional<UUID> followedPlayer() {
        return brain.followedPlayer();
    }

    /** Ends the follow the come action started. The caller already checked who may stop him. Server thread only. */
    public void stopFollowing() {
        brain.stopFollowing((ServerLevel) level());
    }

    /** His current mood, read for the bridge's player_chat snapshot. Server thread only. */
    public Mood mood() {
        return brain.mood();
    }

    /** Dev: changes his mood now. */
    public void setMood(Mood mood) {
        brain.setMood(mood);
    }

    /** Dev: the odds of his next decision, as text. Empty when not on the server. */
    public String describeOdds() {
        if (level() instanceof ServerLevel serverLevel) {
            return brain.describeOdds(this, serverLevel);
        }
        return "";
    }

    // Server only, every tick: the brain decides every 10-30 s, the goals execute every tick.
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        brain.tick(this, level);
        // Once a second is enough: the Scepter only changes hands on a coup.
        if (tickCount % TICKS_PER_SECOND == 0) {
            showScepterWhileHeRules(level);
        }
    }

    // He holds the Scepter in hand while he rules, and the hand is empty once a player has taken it.
    private void showScepterWhileHeRules(ServerLevel level) {
        boolean rules = !StoryData.get(level.getServer()).throne().heldByPlayer();
        ItemStack wanted = rules ? new ItemStack(ModItems.SCEPTER) : ItemStack.EMPTY;
        if (ItemStack.matches(getMainHandItem(), wanted)) {
            return;
        }
        setItemSlot(EquipmentSlot.MAINHAND, wanted);
        // It only shows who rules: it must never drop, or the token of power would be copied.
        setDropChance(EquipmentSlot.MAINHAND, 0f);
    }

    // Dead or unloaded: his boss bars must go with him, so they never linger on screen.
    @Override
    public void onRemoval(Entity.RemovalReason reason) {
        super.onRemoval(reason);
        // Server side: a running meeting sends the player back before he disappears.
        if (level() instanceof ServerLevel serverLevel) {
            brain.abortMeeting(serverLevel);
        }
        brain.onRemoved();
    }

    // A player's hit is what makes him trust people less. Super decides whether the hit landed.
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && source.getEntity() instanceof Player player) {
            offendedBy(player.getUUID());
            brain.onHurtBy(this, level, player);
        }
        return hurt;
    }

    // Death, not removal: onRemoval also runs on unload, and an unloaded chunk must never schedule a respawn.
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel serverLevel) {
            NpcRespawn.onDeath(serverLevel, this, source);
        }
    }

    // Right-click. Runs on both sides; NpcSpeech only talks on the server, so the line appears once.
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        // The server decides and speaks; the client would otherwise print its own click line over a payment.
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        noticed();
        ItemStack held = player.getItemInHand(hand);
        // A pie in the main hand is a gift, not a click. Only an accepted gift takes the pie from the hand.
        if (hand == InteractionHand.MAIN_HAND && held.is(Items.PUMPKIN_PIE)) {
            if (level() instanceof ServerLevel serverLevel
                    && brain.receiveGift(this, serverLevel, player)
                    && !player.isCreative()) {
                held.shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
        // An item of an accepted price goes toward being taken back.
        if (hand == InteractionHand.MAIN_HAND
                && player instanceof ServerPlayer serverPlayer
                && Comebacks.pay(this, serverPlayer, held)) {
            return InteractionResult.SUCCESS;
        }
        // A requested item pays a debt the player owes him; with no debt for it, it is not taken and the click goes on.
        if (hand == InteractionHand.MAIN_HAND
                && level() instanceof ServerLevel serverLevel
                && DebtPayments.pay(this, serverLevel, player, held)) {
            return InteractionResult.SUCCESS;
        }
        // The click line is said in the language the world chose; English until the world has one.
        NpcSpeech.say(this, NpcSpeech.inWorldLanguage(this, CLICK_LINES, CLICK_LINES_PT).pick(ThreadLocalRandom.current()));
        return InteractionResult.SUCCESS;
    }

    // Always show the name tag above his head, like a player. The name comes from lang/en_us.json.
    @Override
    public boolean shouldShowName() {
        return true;
    }
}
