package io.github.luneto10.machiavillager.minecraft;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** The small pieces every /machiavillager command shares: who may run it, and how it answers. */
public final class CommandSupport {
    // Operators only: the spawn, bridge, brain and ai subtrees check this themselves, so the root stays open to everyone.
    public static final Predicate<CommandSourceStack> OPERATOR = Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);

    private CommandSupport() {}

    /** Answers the one who typed the command, and nobody else: not logged to the other operators. */
    public static void reply(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal(message), false);
    }

    /** Answers with a failure, shown in red. */
    public static void fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
    }

    /** The id of the player who typed the command. Fails early from the console, which has no player. */
    public static UUID playerId(CommandSourceStack source) throws CommandSyntaxException {
        return source.getPlayerOrException().getUUID();
    }
}
