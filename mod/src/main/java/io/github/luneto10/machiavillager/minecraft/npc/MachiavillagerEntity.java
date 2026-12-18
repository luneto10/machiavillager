package io.github.luneto10.machiavillager.minecraft.npc;

import io.github.luneto10.machiavillager.domain.Barks;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.NpcAction;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;

import io.github.luneto10.machiavillager.minecraft.behavior.NpcBrain;
import io.github.luneto10.machiavillager.minecraft.debt.DebtPayments;
import net.minecraft.core.BlockPos;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** The Machiavillager NPC. Act 1 body: follows the nearest player, wanders, talks when clicked. */
public class MachiavillagerEntity extends PathfinderMob {
    private static final double MAX_HEALTH = 40.0;
    private static final double MOVEMENT_SPEED = 0.3;
    private static final double FOLLOW_SPEED = 1.0;   // multiplier of MOVEMENT_SPEED
    private static final double STROLL_SPEED = 0.6;
    private static final float LOOK_DISTANCE = 8.0f;

    private static final Barks CLICK_LINES_PT = new Barks(
            "Precisa de algo, parceiro? Eu tenho... oportunidades.",
            "Sabe quantas esmeraldas aquela vila está acumulando? Eu contei.",
            "Amizade é um investimento. Espero retorno.",
            "Psiu. Estou planejando. Nada ilegal. Ainda.");

    private static final Barks CLICK_LINES = new Barks(
            "Need something, partner? I have... opportunities.",
            "Do you know how many emeralds that village is hoarding? I counted.",
            "Friendship is an investment. I expect returns.",
            "Shh. I'm planning. Nothing illegal. Yet.");

    // Set by the bridge while an action speaks; not saved, since speech never outlives the server session.
    private boolean speaking;
    private final NpcBrain brain = new NpcBrain(this::isSpeaking);

    public MachiavillagerEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED);
    }

    // Lower number = higher priority. Goals sharing a flag (MOVE/LOOK) compete; different flags run together.
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        // brain is still null while the Mob constructor calls registerGoals(). The method references are only
        // invoked later, at tick time, when brain exists, so this is safe.
        goalSelector.addGoal(1, new MeetingGoal(this, this::brainMeetingPartner));
        goalSelector.addGoal(2, new FollowPlayerGoal(
                this, FOLLOW_SPEED, this::brainFollowTarget, this::brainTryStartCatchUp, this::brainCatchUpLine));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, STROLL_SPEED));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, LOOK_DISTANCE));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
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
        // A requested item pays a debt the player owes him; with no debt for it, it is not taken and the click goes on.
        if (hand == InteractionHand.MAIN_HAND
                && level() instanceof ServerLevel serverLevel
                && DebtPayments.pay(this, serverLevel, player, held)) {
            return InteractionResult.SUCCESS;
        }
        // The click line is said in the language the world chose; English until the world has one.
        NpcLanguage language = level() instanceof ServerLevel serverLevel
                ? StoryData.get(serverLevel.getServer()).npcLanguage().orElse(NpcLanguage.ENGLISH)
                : NpcLanguage.ENGLISH;
        Barks lines = language == NpcLanguage.PORTUGUESE_BR ? CLICK_LINES_PT : CLICK_LINES;
        NpcSpeech.say(this, lines.pick(ThreadLocalRandom.current()));
        return InteractionResult.SUCCESS;
    }

    // Always show the name tag above his head, like a player. The name comes from lang/en_us.json.
    @Override
    public boolean shouldShowName() {
        return true;
    }

    // He is a character, not a random mob: never despawn.
    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }
}
