package io.github.luneto10.machiavillager.minecraft.story;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PlanCodecTest {
    // The save's "plan" field, read as a plain codec over the whole saved map.
    private static final Codec<Optional<Plan>> FIELD = PlanCodec.FIELD.codec();

    @Test
    void oldSave_withoutAPlan_loadsWithNoPlan() {
        // A save from before the plan: only the story fields exist.
        JsonElement oldSave = JsonParser.parseString("{\"ambition\":1.0,\"phase\":\"SEEDS\"}");

        assertEquals(Optional.empty(), FIELD.parse(JsonOps.INSTANCE, oldSave).result().orElseThrow());
    }

    @Test
    void plan_roundTripsWithTargetAndLock() {
        Plan plan = new Plan(Scheme.THE_ORDER, Optional.of(new Plan.Target(120, -340)), true);

        assertEquals(Optional.of(plan), roundTrip(Optional.of(plan)));
    }

    @Test
    void plan_roundTripsWithoutTarget() {
        Plan plan = new Plan(Scheme.LEGION, Optional.empty(), false);

        assertEquals(Optional.of(plan), roundTrip(Optional.of(plan)));
    }

    @Test
    void unknownScheme_failsTheLoadInsteadOfGuessing() {
        JsonElement broken = JsonParser.parseString("{\"plan\":{\"scheme\":\"nope\",\"locked\":false}}");

        assertTrue(FIELD.parse(JsonOps.INSTANCE, broken).result().isEmpty());
    }

    private static Optional<Plan> roundTrip(Optional<Plan> plan) {
        JsonElement encoded = FIELD.encodeStart(JsonOps.INSTANCE, plan).result().orElseThrow();
        return FIELD.parse(JsonOps.INSTANCE, encoded).result().orElseThrow();
    }
}
