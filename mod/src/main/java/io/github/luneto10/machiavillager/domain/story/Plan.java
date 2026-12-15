package io.github.luneto10.machiavillager.domain.story;

import java.util.Objects;
import java.util.Optional;

/**
 * His plan for this world: one scheme, rolled once, and the village it is aimed at. Immutable.
 *
 * @param scheme the scheme he runs
 * @param target the village the plan is aimed at; empty until he finds one
 * @param locked true once the closing question was asked: the scheme can no longer change
 */
public record Plan(Scheme scheme, Optional<Target> target, boolean locked) {

    /**
     * A village as block coordinates. Plain numbers, so the domain holds no Minecraft types.
     *
     * @param x the village's block x coordinate
     * @param z the village's block z coordinate
     */
    public record Target(int x, int z) {
    }

    /** Null checks only. */
    public Plan {
        Objects.requireNonNull(scheme, "scheme");
        Objects.requireNonNull(target, "target");
    }
}
