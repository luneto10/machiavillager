package io.github.luneto10.machiavillager.minecraft.meeting;

import io.github.luneto10.machiavillager.domain.behavior.SummonBlocker;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import io.github.luneto10.machiavillager.minecraft.world.VillageFinder;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;

/**
 * Everything the brain hands a meeting for one tick, so it travels as one value. {@code blocker} re-checks the
 * summons rules; the cooldown is passed to it as ready, since this summons already spent it.
 */
public record MeetingContext(
        PathfinderMob npc,
        ServerLevel level,
        StoryData data,
        VillageFinder villages,
        Supplier<Optional<SummonBlocker>> blocker) {}
