package io.github.luneto10.machiavillager.minecraft.perception;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * What a fact source reads from: the level, his position, and the village his brain already knows, empty when he
 * knows none. Built on the server thread for one query.
 *
 * @param level the level he is in
 * @param origin his position, the point every distance is measured from
 * @param knownVillage the plan's village or the last one he found, read without any search
 */
public record Scene(ServerLevel level, BlockPos origin, Optional<BlockPos> knownVillage) {}
