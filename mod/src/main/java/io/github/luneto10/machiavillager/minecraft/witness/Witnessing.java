package io.github.luneto10.machiavillager.minecraft.witness;

import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.witness.BreakTally;
import io.github.luneto10.machiavillager.domain.witness.WitnessRules;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerEntity;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;

/**
 * Lets him see what players do in his village: a villager or an iron golem killed in his sight, and the blocks a
 * player breaks close to him, counted per window. Nothing is recorded out of his sight. Server thread only.
 */
public final class Witnessing {
    // The open block-break window of each player. Server thread only, so a plain map is enough.
    private static final Map<UUID, BreakTally> TALLIES = new HashMap<>();

    private Witnessing() {}

    /** Hooks the kills and the block breaks. Call once from the entrypoint, bridge or not. */
    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register(Witnessing::onDeath);
        PlayerBlockBreakEvents.AFTER.register(Witnessing::onBlockBreak);
    }

    // Server thread. Only a player's kill of a villager or an iron golem is seen, and only with a clear line of sight.
    private static void onDeath(LivingEntity entity, DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer killer)) {
            return;
        }
        Optional<GameEventKind> kind = killedKind(entity);
        if (kind.isEmpty()) {
            return;
        }
        Optional<MachiavillagerEntity> npc = nearbyNpc(killer);
        if (npc.isPresent() && WitnessRules.seesKill(npc.get().distanceToSqr(killer), npc.get().hasLineOfSight(killer))) {
            BridgeLifecycle.reportWitnessed(killer, kind.get(), 1);
        }
    }

    // Server thread. Each block counts toward the player's open window while he is close; a closed window is reported once.
    private static void onBlockBreak(
            Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        if (!(player instanceof ServerPlayer breaker)) {
            return;
        }
        Optional<MachiavillagerEntity> npc = nearbyNpc(breaker);
        if (npc.isEmpty() || !WitnessRules.countsBreaks(npc.get().distanceToSqr(breaker))) {
            return;
        }
        UUID id = breaker.getUUID();
        BreakTally.Step step = TALLIES.getOrDefault(id, BreakTally.NONE).breakAt(breaker.level().getGameTime());
        TALLIES.put(id, step.tally());
        if (step.closedCount() > 0) {
            BridgeLifecycle.reportWitnessed(breaker, GameEventKind.BLOCKS_BROKEN, step.closedCount());
        }
    }

    // The NPC when he is in the same dimension as the player; empty when he is not loaded or elsewhere.
    private static Optional<MachiavillagerEntity> nearbyNpc(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        return MachiavillagerLookup.find(server).filter(npc -> npc.level() == player.level());
    }

    private static Optional<GameEventKind> killedKind(LivingEntity entity) {
        if (entity.getType() == EntityTypes.VILLAGER) {
            return Optional.of(GameEventKind.VILLAGER_KILLED);
        }
        if (entity.getType() == EntityTypes.IRON_GOLEM) {
            return Optional.of(GameEventKind.IRON_GOLEM_KILLED);
        }
        return Optional.empty();
    }
}
