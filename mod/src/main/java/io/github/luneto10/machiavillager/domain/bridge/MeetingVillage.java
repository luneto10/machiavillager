package io.github.luneto10.machiavillager.domain.bridge;

/**
 * The village he points out in a meeting, as block coordinates. Plain numbers, so the domain holds no Minecraft types.
 *
 * @param x the village's block x coordinate
 * @param z the village's block z coordinate
 */
public record MeetingVillage(int x, int z) {
}
