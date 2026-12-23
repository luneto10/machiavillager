package io.github.luneto10.machiavillager.minecraft.bridge;

import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.behavior.ComeAnswer;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.behavior.Hearing;
import io.github.luneto10.machiavillager.domain.bridge.Addressed;
import io.github.luneto10.machiavillager.domain.bridge.EventIds;
import io.github.luneto10.machiavillager.domain.bridge.NpcSnapshot;
import io.github.luneto10.machiavillager.domain.bridge.PlayerChatEvent;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerEntity;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.story.PlayerLedgers;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.time.Instant;
import java.util.List;
import java.util.OptionalInt;
import io.github.luneto10.machiavillager.domain.debt.DebtRules;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Builds the player_chat event for a line he hears or a private @m message, with his live state. Server thread
 * only: it reads the world and the story data.
 */
public final class PlayerChatReporter {
    // The schema allows at most this many names in the snapshot.
    static final int MAX_NEARBY_PLAYERS = 16;

    private PlayerChatReporter() {}

    /**
     * The event for this line, or empty when he cannot get it: he must be loaded and, unless the line is private,
     * in the speaker's dimension and within reach. The addressed reason comes from the caller, which decided it;
     * {@code cameRecently} is whether his come cooldown for this player is still running.
     */
    public static Optional<PlayerChatEvent> build(
            MinecraftServer server, ServerPlayer sender, String text, Addressed addressed, boolean cameRecently) {
        Optional<MachiavillagerEntity> found = MachiavillagerLookup.find(server);
        if (found.isEmpty() || !(found.get().level() instanceof ServerLevel level)) {
            return Optional.empty();
        }
        MachiavillagerEntity npc = found.get();
        // A private message is text, not voice: it reaches him at any distance and from any dimension.
        // Distance across dimensions means nothing, so the other dimension is refused first.
        boolean heard = addressed == Addressed.PRIVATE
                || (sender.level() == level && npc.distanceToSqr(sender) <= Hearing.DISTANCE_SQR);
        if (!heard) {
            return Optional.empty();
        }

        // Before the snapshot: talking to him ends his boredom, so a bored mood never answers this very line.
        npc.noticed();
        NpcSnapshot snapshot = snapshot(server, level, npc, sender, cameRecently);
        Commitment commitment = StoryData.get(server).relationships().commitmentOf(sender.getUUID());
        Optional<Stance> stance = StoryData.get(server).relationships().storedStance(sender.getUUID());
        // Counted from his last clear answer, and sent only with a stance: an unknown stance carries no time.
        Optional<Integer> stanceMinutesAgo = stance.isPresent()
                ? commitment.minutesSinceAnswer(level.getGameTime())
                : Optional.empty();
        // The scheme is sent only once his plan exists, so an earlier line carries none.
        Optional<Scheme> scheme = StoryData.get(server).plan().map(Plan::scheme);
        return Optional.of(new PlayerChatEvent(
                EventIds.newEventId(),
                Instant.now(),
                sender.getUUID(),
                sender.getPlainTextName(),
                text,
                addressed,
                Optional.empty(),
                Optional.of(snapshot),
                stance,
                scheme,
                stanceMinutesAgo,
                PlayerLedgers.factsOf(server, sender.getUUID())));
    }

    // Phase and independence come from the story, mood from the brain, affinity toward this speaker.
    // His place and the come rule let him answer "where are you?" and "come here" truthfully.
    private static NpcSnapshot snapshot(
            MinecraftServer server,
            ServerLevel level,
            MachiavillagerEntity npc,
            ServerPlayer sender,
            boolean cameRecently) {
        StoryData story = StoryData.get(server);
        ComeAnswer ifAskedToCome = ComeAnswer.decide(
                npc.mood(),
                story.relationships().caresAbout(sender.getUUID()),
                sender.level() == level,
                cameRecently);
        return new NpcSnapshot(
                story.progress().phase(),
                npc.mood(),
                story.relationships().affinityOf(sender.getUUID()),
                story.relationships().independence(),
                nearbyNames(level, npc),
                level.dimension().identifier().toString(),
                npc.getBlockX(),
                npc.getBlockY(),
                npc.getBlockZ(),
                ifAskedToCome,
                story.isInsultsOptedOut(sender.getUUID()),
                // The day is counted on the overworld, so a request's due day is the same in every dimension.
                OptionalInt.of((int) (server.overworld().getOverworldClockTime() / DebtRules.TICKS_PER_DAY)));
    }

    // Living, non-spectator players within reach of him. The schema caps the list, so the rest are left out.
    private static List<String> nearbyNames(ServerLevel level, MachiavillagerEntity npc) {
        return level.players().stream()
                .filter(player -> !player.isSpectator() && player.isAlive())
                .filter(player -> player.distanceToSqr(npc) <= Hearing.DISTANCE_SQR)
                .limit(MAX_NEARBY_PLAYERS)
                .map(ServerPlayer::getPlainTextName)
                .toList();
    }
}
