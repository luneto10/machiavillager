package io.github.luneto10.machiavillager.minecraft.scepter;

import static io.github.luneto10.machiavillager.minecraft.CommandSupport.OPERATOR;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.reply;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.luneto10.machiavillager.domain.scepter.Throne;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /machiavillager scepter} says who rules; {@code scepter give <player>} makes a player the ruler and
 * {@code scepter return} gives it back to him. Operators only: the story passes it on by itself, and this is the
 * hands-on test of it.
 */
public final class ScepterCommands {
    private ScepterCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> scepter() {
        return Commands.literal("scepter")
                .requires(OPERATOR)
                .executes(context -> {
                    MinecraftServer server = context.getSource().getServer();
                    Throne throne = StoryData.get(server).throne();
                    String ruler = throne.heldByPlayer() ? playerName(server, throne) : "the Machiavillager";
                    reply(context.getSource(), "The Scepter is held by " + ruler + ".");
                    return 1;
                })
                .then(Commands.literal("give")
                        .then(Commands.argument("player", EntityArgument.player()).executes(context -> {
                            ServerPlayer player = EntityArgument.getPlayer(context, "player");
                            MinecraftServer server = context.getSource().getServer();
                            Scepter.pass(server, Throne.machiavillager().seizedBy(player.getUUID(), now(server)));
                            return 1;
                        })))
                .then(Commands.literal("return").executes(context -> {
                    MinecraftServer server = context.getSource().getServer();
                    Scepter.pass(server, Throne.machiavillager());
                    return 1;
                }));
    }

    private static String playerName(MinecraftServer server, Throne throne) {
        ServerPlayer player = server.getPlayerList().getPlayer(throne.holder());
        return player == null ? throne.holder().toString() : player.getName().getString();
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }
}
