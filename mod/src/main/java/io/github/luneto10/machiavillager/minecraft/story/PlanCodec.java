package io.github.luneto10.machiavillager.minecraft.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import java.util.Optional;

/**
 * The save format of his plan: the scheme by its wire name, the target when there is one, and the lock. Kept apart
 * from StoryData so the format can be tested without a running server.
 */
final class PlanCodec {

    // An unknown scheme name fails the load: guessing a scheme would quietly change his plan.
    private static final Codec<Scheme> SCHEME = Codec.STRING.comapFlatMap(PlanCodec::parseScheme, Wire::name);

    private static final Codec<Plan.Target> TARGET = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.INT.fieldOf("x").forGetter(Plan.Target::x),
                    Codec.INT.fieldOf("z").forGetter(Plan.Target::z))
            .apply(instance, Plan.Target::new));

    private static final Codec<Plan> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    SCHEME.fieldOf("scheme").forGetter(Plan::scheme),
                    TARGET.optionalFieldOf("target").forGetter(Plan::target),
                    Codec.BOOL.fieldOf("locked").forGetter(Plan::locked))
            .apply(instance, Plan::new));

    // Optional, so saves from before the plan still load: there is no plan until the first village is found.
    static final MapCodec<Optional<Plan>> FIELD = CODEC.optionalFieldOf("plan");

    private PlanCodec() {}

    private static DataResult<Scheme> parseScheme(String wire) {
        return Wire.parse(Scheme.class, wire)
                .<DataResult<Scheme>>map(DataResult::success)
                .orElseGet(() -> DataResult.error(() -> "unknown scheme"));
    }
}
