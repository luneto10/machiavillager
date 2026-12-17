package io.github.luneto10.machiavillager.minecraft.perception;

import io.github.luneto10.machiavillager.domain.perception.PlayerText;
import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import io.github.luneto10.machiavillager.domain.perception.QueryKind;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * One player by his uuid: health, hunger, the item in his main hand, and the block he looks at within reach. The
 * uuid is checked for its length before it is parsed, so a junk arg never reaches the parser's leniency. The uuid
 * is the player who is talking to him, so he may be in another dimension: asking about oneself is always allowed.
 */
final class PlayerSource implements FactSource {
    private static final int UUID_LENGTH = 36;
    private static final double REACH_BLOCKS = 5.0;
    private static final String NOT_HERE = "that player is not here";

    @Override
    public QueryKind kind() {
        return QueryKind.PLAYER;
    }

    @Override
    public List<String> answer(Scene scene, QueryItem item) {
        Optional<ServerPlayer> player = find(scene, item.arg());
        if (player.isEmpty()) {
            return List.of(NOT_HERE);
        }
        return PlayerText.describe(snapshot(player.get()));
    }

    private static Optional<ServerPlayer> find(Scene scene, String arg) {
        if (arg.length() != UUID_LENGTH) {
            return Optional.empty();
        }

        try {
            UUID uuid = UUID.fromString(arg);
            return Optional.ofNullable(scene.level().getServer().getPlayerList().getPlayer(uuid));
        } catch (IllegalArgumentException notAUuid) {
            return Optional.empty();
        }
    }

    private static PlayerText.Snapshot snapshot(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        boolean hasHeld = !held.isEmpty();
        String heldItem = hasHeld ? BuiltInRegistries.ITEM.getKey(held.getItem()).getPath() : "";

        return new PlayerText.Snapshot(
                player.getGameProfile().name(),
                Math.round(player.getHealth()),
                Math.round(player.getMaxHealth()),
                player.getFoodData().getFoodLevel(),
                heldItem,
                lookingAt(player),
                hasHeld);
    }

    // Only a block counts: a miss or an entity in reach leaves the look part out of the fact.
    private static String lookingAt(ServerPlayer player) {
        HitResult hit = player.pick(REACH_BLOCKS, 0.0f, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            return "";
        }
        Level level = player.level();
        BlockState state = level.getBlockState(block.getBlockPos());
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
    }
}
