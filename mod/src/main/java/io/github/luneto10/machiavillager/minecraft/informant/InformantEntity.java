package io.github.luneto10.machiavillager.minecraft.informant;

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
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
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
 * The informant. He stands at a distance and remembers what one player says out loud. Approached, he walks off and is
 * gone once nobody looks; hit or spoken to, he forgets what he heard. Never saved: a visit ends with the server.
 */
public class InformantEntity extends NpcBody implements Dressed {
    private static final double MOVEMENT_SPEED = 0.25;
    private static final double MAX_HEALTH = 20;
    private static final double FLEE_SPEED = 1.0;
    private static final int CHECK_TICKS = 5;
    private static final int FLEE_RANGE_XZ = 16;
    private static final int FLEE_RANGE_Y = 7;

    private static final Barks CAUGHT_LINES = new Barks("I heard nothing. Nothing at all.", "You never saw me.");
    private static final Barks CAUGHT_LINES_PT = new Barks("Não ouvi nada. Nadinha.", "Você nunca me viu.");

    private final HeardLines heard = new HeardLines();
    private UUID target;
    private String targetName = "";
    private boolean leaving;
    private boolean caught;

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

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(target);
        boolean gone = player == null || player.level() != level;
        if (!leaving) {
            if (!gone) {
                getLookControl().setLookAt(player);
            }
            leaving = gone || tickCount > InformantRules.STAY_TICKS || approached(level);
        }
        if (!leaving || tickCount % CHECK_TICKS != 0) {
            return;
        }
        if (!InformantSpot.seenByAnyone(level, position())) {
            leave();
            return;
        }
        walkAway(level);
    }

    private boolean approached(ServerLevel level) {
        double reach = InformantRules.FLEE_DISTANCE * InformantRules.FLEE_DISTANCE;
        return level.players().stream()
                .anyMatch(player -> !player.isSpectator() && player.distanceToSqr(this) <= reach);
    }

    private void walkAway(ServerLevel level) {
        Player near = level.getNearestPlayer(this, -1);
        if (near == null || !getNavigation().isDone()) {
            return;
        }
        Vec3 away = DefaultRandomPos.getPosAway(this, FLEE_RANGE_XZ, FLEE_RANGE_Y, near.position());
        if (away != null) {
            getNavigation().moveTo(away.x, away.y, away.z, FLEE_SPEED);
        }
    }

    // Out of sight: what he heard goes to the backend, unless he was caught or heard nothing.
    private void leave() {
        if (!heard.lines().isEmpty()) {
            BridgeLifecycle.reportInformant(target, targetName, heard.lines());
        }
        discard();
    }

    private void catchHim(Player player) {
        if (caught) {
            return;
        }
        caught = true;
        leaving = true;
        heard.clear();
        playSound(SoundEvents.VILLAGER_NO, 1.0f, 1.0f);
        NpcSpeech.say(this, NpcSpeech.inWorldLanguage(this, CAUGHT_LINES, CAUGHT_LINES_PT)
                .pick(ThreadLocalRandom.current()));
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
