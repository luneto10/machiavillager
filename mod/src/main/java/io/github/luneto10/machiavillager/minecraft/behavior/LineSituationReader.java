package io.github.luneto10.machiavillager.minecraft.behavior;

import io.github.luneto10.machiavillager.domain.behavior.Hearing;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.debt.LastRequest;
import io.github.luneto10.machiavillager.domain.debt.RequestOutcome;
import io.github.luneto10.machiavillager.domain.lines.AffinityBand;
import io.github.luneto10.machiavillager.domain.lines.LineSituation;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;

/**
 * Reads the world situation a mutter line is picked for. Only this class reads the live level; the choice itself is
 * the pure {@link LineSituation#pick}. Server side only.
 */
final class LineSituationReader {
    // Vanilla night: the overworld day is 24000 ticks, and the dark sky runs from tick 13000 to 23000.
    private static final long DAY_LENGTH_TICKS = 24_000L;
    private static final long NIGHT_START_TICK = 13_000L;
    private static final long NIGHT_END_TICK = 23_000L;

    private LineSituationReader() {}

    /** A player he speaks to in a mutter: the name, and whether it is a request mark that news clears. */
    record Named(UUID player, String name, boolean requestMark) {}

    /**
     * The situation for the NPC right now: a debtor in whisper range, then a player whose request just ended, then a
     * despised player, then rain or thunder, then night.
     */
    static LineSituation read(PathfinderMob npc, ServerLevel level, StoryData data) {
        Optional<RequestOutcome> outcome = markedNear(npc, level, data)
                .flatMap(named -> data.lastRequestOf(named.player()))
                .map(LastRequest::outcome);
        return LineSituation.pick(
                debtorName(npc, level, data).isPresent(),
                outcome.filter(RequestOutcome.FAILED::equals).isPresent(),
                outcome.filter(RequestOutcome.DELIVERED::equals).isPresent(),
                returnedNear(npc, level, data).isPresent(),
                despisedNear(npc, level, data.relationships()),
                level.isRaining() || level.isThundering(),
                isNight(level));
    }

    /** The player the situation names, or empty: the debtor for a debtor line, the marked player for a request line. */
    static Optional<Named> named(PathfinderMob npc, ServerLevel level, StoryData data, LineSituation situation) {
        return switch (situation) {
            case DEBTOR_NEAR -> debtorName(npc, level, data);
            case FAILED_REQUEST_NEAR, DELIVERED_REQUEST_NEAR -> markedNear(npc, level, data);
            case RETURNED_NEAR -> returnedNear(npc, level, data);
            default -> Optional.empty();
        };
    }

    /** The debtor in whisper range, empty when no one there still owes him. */
    private static Optional<Named> debtorName(PathfinderMob npc, ServerLevel level, StoryData data) {
        for (ServerPlayer player : level.players()) {
            if (inWhisperRange(npc, player) && data.openDebtOf(player.getUUID()).isPresent()) {
                return Optional.of(new Named(player.getUUID(), player.getPlainTextName(), false));
            }
        }
        return Optional.empty();
    }

    /** A player in whisper range whose request ended and is marked, empty when none is. */
    private static Optional<Named> markedNear(PathfinderMob npc, ServerLevel level, StoryData data) {
        for (ServerPlayer player : level.players()) {
            if (inWhisperRange(npc, player) && data.lastRequestOf(player.getUUID()).isPresent()) {
                return Optional.of(new Named(player.getUUID(), player.getPlainTextName(), true));
            }
        }
        return Optional.empty();
    }

    /** A player in whisper range who came back after a long absence and has not been remarked on yet, or empty. */
    private static Optional<Named> returnedNear(PathfinderMob npc, ServerLevel level, StoryData data) {
        for (ServerPlayer player : level.players()) {
            if (inWhisperRange(npc, player) && data.isReturned(player.getUUID())) {
                return Optional.of(new Named(player.getUUID(), player.getPlainTextName(), false));
            }
        }
        return Optional.empty();
    }

    private static boolean inWhisperRange(PathfinderMob npc, ServerPlayer player) {
        return npc.distanceToSqr(player) <= Hearing.WHISPER_DISTANCE_SQR
                && player.isAlive()
                && !player.isSpectator();
    }

    // Any other living player inside whisper range whom he despises. The NPC is not a player, so none is skipped.
    private static boolean despisedNear(PathfinderMob npc, ServerLevel level, Relationships relationships) {
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive()) {
                continue;
            }
            boolean inRange = npc.distanceToSqr(player) <= Hearing.WHISPER_DISTANCE_SQR;
            if (inRange && AffinityBand.of(relationships.affinityOf(player.getUUID())) == AffinityBand.DESPISED) {
                return true;
            }
        }
        return false;
    }

    // The overworld clock, as WorldSource reads it, so the night means the same in every dimension.
    private static boolean isNight(ServerLevel level) {
        long tick = Math.floorMod(level.getOverworldClockTime(), DAY_LENGTH_TICKS);
        return tick >= NIGHT_START_TICK && tick < NIGHT_END_TICK;
    }
}
