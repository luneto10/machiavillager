package io.github.luneto10.machiavillager.minecraft.behavior;

import io.github.luneto10.machiavillager.domain.behavior.Hearing;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.lines.AffinityBand;
import io.github.luneto10.machiavillager.domain.lines.LineSituation;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.Optional;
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

    /**
     * The situation for the NPC right now: a debtor in whisper range, then a despised player, then rain or thunder,
     * then night.
     */
    static LineSituation read(PathfinderMob npc, ServerLevel level, StoryData data) {
        return LineSituation.pick(
                debtorName(npc, level, data).isPresent(),
                despisedNear(npc, level, data.relationships()),
                level.isRaining() || level.isThundering(),
                isNight(level));
    }

    /** The name of a player in whisper range who still owes him, empty when none does. */
    static Optional<String> debtorName(PathfinderMob npc, ServerLevel level, StoryData data) {
        for (ServerPlayer player : level.players()) {
            boolean inRange = npc.distanceToSqr(player) <= Hearing.WHISPER_DISTANCE_SQR;
            if (inRange && player.isAlive() && !player.isSpectator() && data.openDebtOf(player.getUUID()).isPresent()) {
                return Optional.of(player.getPlainTextName());
            }
        }
        return Optional.empty();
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
