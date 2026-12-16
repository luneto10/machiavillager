package io.github.luneto10.machiavillager.minecraft.behavior;

import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.StoryProgress;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.PathfinderMob;

/**
 * Dev only: shows what the brain is doing as boss bars at the top of the screen. Four bars: the decision
 * countdown, the story and the AI model line (shared by everyone), and one relationship bar per player.
 * Does nothing in a normal game. Owned by one brain, so each Machiavillager has its own bars.
 */
final class BrainDebugOverlay {
    private static final boolean ENABLED = FabricLoader.getInstance().isDevelopmentEnvironment();
    // Boss bars are cheap, but there is no need to rebuild them every tick.
    private static final int REFRESH_INTERVAL_TICKS = 10;
    private static final int TICKS_PER_SECOND = 20;
    private static final String CARES_MARK = " ♥";
    private static final int AMBITION_SCALE = 100;
    private static final String SEPARATOR = " · ";

    private final ServerBossEvent decisionBar = newBar(BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
    private final ServerBossEvent storyBar =
            newBar(BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);
    // White, the neutral color: it shows which model answered, not a value that moves.
    private final ServerBossEvent aiBar = newBar(BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
    private final Map<UUID, ServerBossEvent> relationshipBars = new HashMap<>();

    /**
     * Updates the bars and their viewers. Only refreshes every few ticks, and only in dev. Everything that costs
     * something to read comes as a supplier, so a normal game reads none of it. {@code meetingWith} gives the name
     * of the player in the meeting, or null when there is none.
     */
    void show(
            PathfinderMob npc,
            ServerLevel level,
            Supplier<String> actionText,
            Mood mood,
            int ticksUntilNextDecision,
            int maxDecisionTicks,
            Supplier<StoryData> story,
            Supplier<String> meetingWith,
            Supplier<String> aiLine) {
        // Dev only, and only on the refresh tick.
        if (!ENABLED || npc.tickCount % REFRESH_INTERVAL_TICKS != 0) {
            return;
        }
        StoryData data = story.get();
        StoryProgress progress = data.progress();
        String meetingPlayer = meetingWith.get();

        // The shared bars come first: the decision countdown and the story.
        // The dice is paused during a meeting, so the decision bar shows the meeting instead of a frozen countdown.
        if (meetingPlayer != null) {
            updateMeetingBar(meetingPlayer, mood);
        } else {
            updateDecisionBar(actionText.get(), mood, ticksUntilNextDecision, maxDecisionTicks);
        }
        updateStoryBar(progress);
        updateAiBar(aiLine.get());

        // Sync who sees the shared bars: new players join, players who left are removed.
        syncViewers(level);

        // Each player sees their own relationship bar, so affinity is never shown to the wrong person.
        for (ServerPlayer player : level.players()) {
            updateRelationshipBar(player, data.relationships(), data.plan());
        }
    }

    /** Removes every bar from every viewer. Called when he is removed from the world. */
    void hideAll() {
        decisionBar.removeAllPlayers();
        storyBar.removeAllPlayers();
        aiBar.removeAllPlayers();
        relationshipBars.values().forEach(ServerBossEvent::removeAllPlayers);
        relationshipBars.clear();
    }

    private void updateDecisionBar(String action, Mood mood, int ticksUntilNextDecision, int maxDecisionTicks) {
        int seconds = (int) Math.ceil(Math.max(ticksUntilNextDecision, 0) / (double) TICKS_PER_SECOND);
        // Zero-padded so the text keeps the same width while the timer counts down.
        decisionBar.setName(Component.literal(
                action + SEPARATOR + mood + SEPARATOR + "next " + String.format("%02d", seconds) + "s"));
        decisionBar.setProgress(Math.clamp((float) ticksUntilNextDecision / maxDecisionTicks, 0.0f, 1.0f));
    }

    private void updateMeetingBar(String playerName, Mood mood) {
        decisionBar.setName(Component.literal(
                "Meeting(" + playerName + ")" + SEPARATOR + mood + SEPARATOR + "dice paused"));
        // Full bar: the countdown is paused, so a shrinking bar would look broken.
        decisionBar.setProgress(1.0f);
    }

    private void updateStoryBar(StoryProgress progress) {
        // The story bar is colored by phase, so the danger of the story is visible at a glance.
        storyBar.setName(Component.literal(
                progress.phase() + SEPARATOR + "ambition " + (int) progress.ambition()));
        storyBar.setProgress((float) (progress.ambition() / AMBITION_SCALE));
        storyBar.setColor(colorOf(progress.phase()));
    }

    // Text only, so the bar stays full: a progress value would mean nothing here.
    private void updateAiBar(String text) {
        aiBar.setName(Component.literal(text));
        aiBar.setProgress(1.0f);
    }

    // Exhaustive on purpose: a new phase must pick a bar color before this compiles.
    private static BossEvent.BossBarColor colorOf(Phase phase) {
        return switch (phase) {
            case PARTNER -> BossEvent.BossBarColor.GREEN;
            case SEEDS -> BossEvent.BossBarColor.YELLOW;
            case PROPOSAL -> BossEvent.BossBarColor.PURPLE;
            case REGIME, WAR -> BossEvent.BossBarColor.RED;
        };
    }

    // Adds every player in the level to the shared bars, and removes whoever has left.
    private void syncViewers(ServerLevel level) {
        Set<ServerPlayer> present = new HashSet<>(level.players());
        for (ServerPlayer player : present) {
            decisionBar.addPlayer(player);
            storyBar.addPlayer(player);
            aiBar.addPlayer(player);
        }
        removeAbsent(decisionBar, present);
        removeAbsent(storyBar, present);
        removeAbsent(aiBar, present);

        // A relationship bar belongs to one player: drop it once that player is gone.
        Set<UUID> presentIds = new HashSet<>();
        present.forEach(player -> presentIds.add(player.getUUID()));
        relationshipBars.entrySet().removeIf(entry -> {
            if (presentIds.contains(entry.getKey())) {
                return false;
            }
            entry.getValue().removeAllPlayers();
            return true;
        });
    }

    // Iterates a copy: removing a viewer while looping over the live collection would break the loop.
    private static void removeAbsent(ServerBossEvent bar, Set<ServerPlayer> present) {
        List<ServerPlayer> viewers = new ArrayList<>(bar.getPlayers());
        for (ServerPlayer viewer : viewers) {
            if (!present.contains(viewer)) {
                bar.removePlayer(viewer);
            }
        }
    }

    private void updateRelationshipBar(ServerPlayer player, Relationships relationships, Optional<Plan> plan) {
        UUID playerId = player.getUUID();
        ServerBossEvent bar = relationshipBars.computeIfAbsent(
                playerId, id -> newBar(BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10));
        bar.addPlayer(player);

        int affinity = relationships.affinityOf(playerId);
        boolean cares = relationships.caresAbout(playerId);
        String heart = cares ? CARES_MARK : "";
        // The scheme follows the stance, and only shows once his plan exists.
        String scheme = plan.map(current -> SEPARATOR + Wire.name(current.scheme())).orElse("");
        bar.setName(Component.literal("You" + SEPARATOR + "affinity " + affinity
                + SEPARATOR + "independence " + relationships.independence()
                + SEPARATOR + Wire.name(relationships.commitmentOf(playerId).stance()) + scheme + heart));
        bar.setProgress((float) affinity / Relationships.MAX);
        bar.setColor(cares ? BossEvent.BossBarColor.PINK : BossEvent.BossBarColor.BLUE);
    }

    private static ServerBossEvent newBar(BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay) {
        return new ServerBossEvent(UUID.randomUUID(), Component.empty(), color, overlay);
    }
}
