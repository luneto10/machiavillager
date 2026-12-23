package io.github.luneto10.machiavillager.minecraft.informant;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.Barks;
import io.github.luneto10.machiavillager.domain.behavior.Hearing;
import io.github.luneto10.machiavillager.domain.informant.HeardLines;
import io.github.luneto10.machiavillager.domain.informant.InformantRules;
import io.github.luneto10.machiavillager.domain.look.Outfit;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.npc.Dressed;
import io.github.luneto10.machiavillager.minecraft.npc.NpcBody;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import java.util.List;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.core.Holder;
import java.util.Random;
import io.github.luneto10.machiavillager.domain.time.Countdown;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The informant. He stands at a distance and remembers what one player says out loud, turning a page or humming now
 * and then. Caught (approached, hit or spoken to), he blurts an excuse, runs and vanishes; left alone, he walks off and
 * is gone once nobody looks. Either way what he heard is reported. Never saved: a visit ends with the server.
 */
public class InformantEntity extends NpcBody implements Dressed {
    private static final double MOVEMENT_SPEED = 0.25;
    private static final double MAX_HEALTH = 20;
    private static final double WALK_SPEED = 1.0;
    private static final double RUN_SPEED = 1.7;
    private static final int CHECK_TICKS = 5;
    private static final int FLEE_RANGE_XZ = 16;
    private static final int FLEE_RANGE_Y = 7;

    private static final Barks CAUGHT_LINES = new Barks("I was just passing by!", "Nothing to see here!");
    private static final Barks CAUGHT_LINES_PT = new Barks("Eu só estava passando!", "Não tem nada pra ver aqui!");

    // Our own names for one recording each (assets/machiavillager/sounds.json): the game picks among several takes of
    // a page or a villager at random, and they differ far more in loudness than the approach does.
    private static final Holder<SoundEvent> PAGE_SOUND = ownSound("informant.page");
    private static final Holder<SoundEvent> HUM_SOUND = ownSound("informant.hum");

    private final HeardLines heard = new HeardLines();
    private UUID target;
    private String targetName = "";
    private boolean leaving;
    private double noiseDistance;
    private int runTicksLeft = -1;
    private final Countdown noise = Countdown.randomBetween(
            InformantRules.MIN_NOISE_TICKS, InformantRules.MAX_NOISE_TICKS, new Random());

    public InformantEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return baseAttributes(MAX_HEALTH, MOVEMENT_SPEED);
    }

    @Override
    public Outfit outfit() {
        return Outfit.INFORMANT;
    }

    void spyOn(ServerPlayer player) {
        target = player.getUUID();
        targetName = player.getPlainTextName();
        // He makes no footsteps; his only sounds are the two sent to the player he spies on.
        setSilent(true);
        // A turned page is how he arrives; the next noise comes after a random wait.
        noiseDistance = distanceTo(player);
        rustle(player);
        noise.restart();
    }

    /** A line the player he spies on said out loud; kept when he is close enough and still listening. */
    void hear(ServerPlayer speaker, String line) {
        if (!leaving && speaker.getUUID().equals(target) && speaker.level() == level()
                && distanceToSqr(speaker) <= Hearing.DISTANCE_SQR) {
            heard.add(line);
        }
    }

    /** What he would report if he left now. */
    public List<String> heard() {
        return heard.lines();
    }

    public boolean isLeaving() {
        return leaving;
    }

    private static Holder<SoundEvent> ownSound(String name) {
        return Holder.direct(SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(Machiavillager.MOD_ID, name)));
    }

    public boolean isCaught() {
        return runTicksLeft >= 0;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(target);
        boolean gone = player == null || player.level() != level;
        if (isCaught()) {
            run(level);
            return;
        }
        // The master himself walked into view: the spy is not needed, so he is gone on the spot.
        if (!gone && tickCount % CHECK_TICKS == 0 && InformantSpot.seesMachi(player)) {
            leave();
            return;
        }
        if (!leaving) {
            if (!gone) {
                getLookControl().setLookAt(player);
                boolean closer = distanceTo(player) <= noiseDistance - InformantRules.APPROACH_STEP;
                if (noise.tick() || closer) {
                    noiseDistance = distanceTo(player);
                    noise.restart();
                    makeNoise(player);
                }
            }
            Player near = approaching(level);
            if (near != null) {
                catchHim(near);
                return;
            }
            leaving = gone || tickCount > InformantRules.STAY_TICKS;
        }
        if (!leaving || tickCount % CHECK_TICKS != 0) {
            return;
        }
        if (!InformantSpot.seenByAnyone(level, position())) {
            leave();
            return;
        }
        moveAway(level, WALK_SPEED);
    }

    private Player approaching(ServerLevel level) {
        double reach = InformantRules.CATCH_DISTANCE * InformantRules.CATCH_DISTANCE;
        return level.players().stream()
                .filter(player -> !player.isSpectator() && player.distanceToSqr(this) <= reach)
                .findFirst()
                .orElse(null);
    }

    // Caught: a short run, then he is simply not there any more, whoever is looking.
    private void run(ServerLevel level) {
        if (runTicksLeft-- <= 0) {
            leave();
            return;
        }
        moveAway(level, RUN_SPEED);
    }

    private void moveAway(ServerLevel level, double speed) {
        Player near = level.getNearestPlayer(this, -1);
        if (near == null || !getNavigation().isDone()) {
            return;
        }
        Vec3 away = DefaultRandomPos.getPosAway(this, FLEE_RANGE_XZ, FLEE_RANGE_Y, near.position());
        if (away != null) {
            getNavigation().moveTo(away.x, away.y, away.z, speed);
        }
    }

    // Gone, and what he heard goes to the backend at once.
    private void leave() {
        if (!heard.lines().isEmpty()) {
            BridgeLifecycle.reportInformant(target, targetName, heard.lines());
        }
        puff();
        discard();
    }

    // A puff of smoke where he stood, so he visibly disappears.
    private void puff() {
        ServerLevel level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 1.0, getZ(), 30, 0.3, 0.6, 0.3, 0.02);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.0, getZ(), 25, 0.3, 0.6, 0.3, 0.01);
    }

    // He speaks up by himself and drops whatever walk he was on, so the run starts at once.
    private void catchHim(Player player) {
        if (isCaught()) {
            return;
        }
        leaving = true;
        runTicksLeft = InformantRules.RUN_TICKS;
        getNavigation().stop();
        NpcSpeech.say(this, NpcSpeech.inWorldLanguage(this, CAUGHT_LINES, CAUGHT_LINES_PT)
                .pick(ThreadLocalRandom.current()));
    }

    private void makeNoise(ServerPlayer player) {
        if (getRandom().nextBoolean()) {
            rustle(player);
        } else {
            hum(player);
        }
    }

    private void rustle(ServerPlayer player) {
        playFor(player, PAGE_SOUND, InformantRules.pageVolume(distanceTo(player)));
    }

    private void hum(ServerPlayer player) {
        playFor(player, HUM_SOUND, InformantRules.humVolume(distanceTo(player)));
    }

    // Sent to the player he spies on and nobody else, a few blocks from them in his direction.
    private void playFor(ServerPlayer player, Holder<SoundEvent> sound, float volume) {
        Vec3 toward = position().subtract(player.position()).normalize();
        Vec3 at = player.position().add(toward.scale(InformantRules.SOUND_DISTANCE));
        player.connection.send(new ClientboundSoundPacket(
                sound, SoundSource.NEUTRAL, at.x, at.y, at.z, volume, 1.0f, player.getRandom().nextLong()));
    }

    // A player's hit catches him and does no harm. Only /kill and the void remove him otherwise.
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() instanceof ServerPlayer player) {
            catchHim(player);
            return false;
        }
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurtServer(level, source, amount);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide()) {
            catchHim(player);
        }
        return InteractionResult.SUCCESS;
    }
}
