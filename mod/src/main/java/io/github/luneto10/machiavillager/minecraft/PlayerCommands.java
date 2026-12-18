package io.github.luneto10.machiavillager.minecraft;

import static io.github.luneto10.machiavillager.minecraft.CommandSupport.OPERATOR;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.playerId;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.reply;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.luneto10.machiavillager.bridge.BridgeStatusText;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerEntity;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/**
 * The commands registered in every environment, dev or not: {@code summons on|off} (every player), {@code spawn}
 * and {@code bridge status} (operators). The debugging commands live in {@link DevCommands}.
 */
final class PlayerCommands {
    private PlayerCommands() {}

    static LiteralArgumentBuilder<CommandSourceStack> summons() {
        return Commands.literal("summons")
                .then(Commands.literal("off").executes(context -> runSummons(context, true)))
                .then(Commands.literal("on").executes(context -> runSummons(context, false)));
    }

    static LiteralArgumentBuilder<CommandSourceStack> spawn() {
        return Commands.literal("spawn").requires(OPERATOR).executes(PlayerCommands::runSpawn);
    }

    // /machiavillager bridge status: operators only, and never shows the URL or the token.
    static LiteralArgumentBuilder<CommandSourceStack> bridge() {
        return Commands.literal("bridge")
                .requires(OPERATOR)
                .then(Commands.literal("status").executes(PlayerCommands::runBridgeStatus));
    }

    private static int runBridgeStatus(CommandContext<CommandSourceStack> context) {
        String message = BridgeLifecycle.current()
                .map(client -> BridgeStatusText.describe(
                        client.state(), client.connectedSince(), client.nextAttemptAt(), Instant.now()))
                .orElse("Bridge: OFF (not started, see the log)");
        reply(context.getSource(), message);
        return 1;
    }

    // Saves the choice for the player who typed it; the brain checks it before any summons.
    private static int runSummons(CommandContext<CommandSourceStack> context, boolean optOut)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        UUID playerId = playerId(source);
        StoryData.get(source.getServer()).setOptedOut(playerId, optOut);
        reply(source, optOut ? "He will not summon you anymore." : "He may summon you again.");
        return 1;
    }

    static LiteralArgumentBuilder<CommandSourceStack> insults() {
        return Commands.literal("insults")
                .then(Commands.literal("off").executes(context -> runInsults(context, true)))
                .then(Commands.literal("on").executes(context -> runInsults(context, false)));
    }

    // Saves the choice for the player who typed it; he reads it before he insults them or picks them for a gossip.
    private static int runInsults(CommandContext<CommandSourceStack> context, boolean optOut)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        UUID playerId = playerId(source);
        StoryData.get(source.getServer()).setInsultsOptedOut(playerId, optOut);
        reply(source, optOut ? "He will not insult you anymore." : "He may insult you again.");
        return 1;
    }

    // There is only one Machiavillager: if he already exists, he is brought to you instead.
    private static int runSpawn(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        Vec3 pos = source.getPosition();

        List<MachiavillagerEntity> existing = MachiavillagerLookup.findAll(source.getServer());
        if (!existing.isEmpty()) {
            MachiavillagerEntity npc = existing.getFirst();
            npc.teleportTo(source.getLevel(), pos.x, pos.y, pos.z, Set.of(), npc.getYRot(), npc.getXRot(), true);

            // He is here now, so a pending respawn would only make a second one.
            StoryData.get(source.getServer()).clearRespawn();
            reply(source, "Machiavillager already exists. He came to you.");
            return 1;
        }

        ModEntities.MACHIAVILLAGER.spawn(source.getLevel(), BlockPos.containing(pos), EntitySpawnReason.COMMAND);

        // Created now, so the respawn saved for his death is no longer needed.
        StoryData.get(source.getServer()).clearRespawn();
        reply(source, "Machiavillager has arrived. Hide your emeralds.");
        return 1;
    }
}
